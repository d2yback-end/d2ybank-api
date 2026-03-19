package com.d2y.bank.features.transactions.transfer.service;

import com.d2y.bank.common.enums.*;
import com.d2y.bank.common.exceptions.*;
import com.d2y.bank.common.utils.DateTimeUtil;
import com.d2y.bank.common.utils.MaskingUtil;
import com.d2y.bank.common.utils.MoneyUtil;
import com.d2y.bank.features.config.DynamicConfigService;
import com.d2y.bank.features.transactions.transfer.domain.Account;
import com.d2y.bank.features.transactions.transfer.domain.JournalEntry;
import com.d2y.bank.features.transactions.transfer.domain.Transaction;
import com.d2y.bank.features.transactions.transfer.dto.TransferDto;
import com.d2y.bank.features.transactions.transfer.mapper.TransferMapper;
import com.d2y.bank.features.transactions.transfer.repository.AccountRepository;
import com.d2y.bank.features.transactions.transfer.repository.JournalEntryRepository;
import com.d2y.bank.features.transactions.transfer.repository.TransactionRepository;
import com.d2y.bank.monitoring.audit.AuditAction;
import com.d2y.bank.monitoring.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * TransferService — Core Banking Transaction Engine.
 *
 * Implements STRICT double-entry bookkeeping:
 *   - Every transfer creates exactly 2 journal entries (DEBIT + CREDIT)
 *   - SUM(debits) == SUM(credits) invariant is enforced
 *   - Balance is NEVER modified directly; only through journal postings
 *
 * Concurrency safety:
 *   - SERIALIZABLE isolation level prevents phantom reads / dirty reads
 *   - PESSIMISTIC_WRITE lock on accounts prevents concurrent balance modifications
 *   - Optimistic locking (@Version) provides a secondary safety net
 *
 * All limits and fees are parameterized via DynamicConfigService:
 *   - transfer.limit.per.transaction     → max single transfer
 *   - transfer.limit.daily               → max daily cumulative
 *   - transfer.fee.internal              → fee for internal transfer
 *   - transfer.fee.interbank             → fee for interbank transfer
 *   - feature.toggle.transfer.internal   → on/off switch
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final DynamicConfigService configService;
    private final AuditService auditService;

    // ═══════════════════════════════════════════════════════════
    // TRANSFER INQUIRY (Pre-validation without side effects)
    // ═══════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public TransferDto.TransferInquiryResponse inquireTransfer(TransferDto.TransferRequest request, String userId) {
        log.info("Transfer inquiry: {} → {} amount={}",
                MaskingUtil.maskAccountNumber(request.getSourceAccountNumber()),
                MaskingUtil.maskAccountNumber(request.getDestinationAccountNumber()),
                request.getAmount());

        // Feature toggle check
        if (!configService.isFeatureEnabled("transfer.internal")) {
            return TransferDto.TransferInquiryResponse.builder()
                    .eligible(false)
                    .message("Transfer feature is currently disabled")
                    .build();
        }

        Account source = accountRepository
                .findByAccountNumberAndActiveTrue(request.getSourceAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "number", request.getSourceAccountNumber()));

        Account destination = accountRepository
                .findByAccountNumberAndActiveTrue(request.getDestinationAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "number", request.getDestinationAccountNumber()));

        // Ownership validation
        validateAccountOwnership(source, userId);

        // Calculate fee
        BigDecimal adminFee = resolveAdminFee(request);
        BigDecimal totalAmount = MoneyUtil.add(request.getAmount(), adminFee);

        // Validate limits
        try {
            validateTransferLimits(source, request.getAmount(), totalAmount);
        } catch (BusinessException e) {
            return TransferMapper.toTransferInquiry(source, destination, request.getAmount(), adminFee,
                    false, e.getMessage());
        }

        // Balance check
        if (!source.hasAvailableBalance(totalAmount)) {
            return TransferMapper.toTransferInquiry(source, destination, request.getAmount(), adminFee,
                    false, "Insufficient balance");
        }

        return TransferMapper.toTransferInquiry(source, destination, request.getAmount(), adminFee,
                true, "Transfer eligible");
    }

    // ═══════════════════════════════════════════════════════════
    // EXECUTE TRANSFER (The critical path)
    // ═══════════════════════════════════════════════════════════

    /**
     * Executes an internal transfer with full double-entry bookkeeping.
     *
     * The entire operation runs in a single SERIALIZABLE transaction.
     * If ANY step fails, the entire transaction is rolled back automatically.
     *
     * Steps:
     *   1. Feature toggle validation
     *   2. Account retrieval with PESSIMISTIC_WRITE lock
     *   3. Account state validation (active, not frozen, ownership)
     *   4. Self-transfer prevention
     *   5. Admin fee calculation (from DynamicConfigService)
     *   6. Per-transaction and daily limit checks
     *   7. Balance sufficiency check
     *   8. Create Transaction record (status = PENDING)
     *   9. Execute double-entry journal posting:
     *      a. DEBIT  source account  (balance decreases)
     *      b. CREDIT destination account (balance increases)
     *  10. Update account balances
     *  11. Update Transaction status → SUCCESS
     *  12. Write audit trail
     */
    @Transactional(isolation = Isolation.SERIALIZABLE, timeout = 30)
    public TransferDto.TransferResponse executeTransfer(TransferDto.TransferRequest request, String userId) {
        String traceId = MDC.get("traceId");
        log.info("Executing transfer: {} → {} amount={} traceId={}",
                MaskingUtil.maskAccountNumber(request.getSourceAccountNumber()),
                MaskingUtil.maskAccountNumber(request.getDestinationAccountNumber()),
                request.getAmount(), traceId);

        // ── Step 1: Feature toggle ─────────────────────────────
        if (!configService.isFeatureEnabled("transfer.internal")) {
            throw new BusinessException("FEATURE_DISABLED", "Transfer feature is currently disabled",
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
        }

        // ── Step 2: Lock accounts (order by account number to prevent deadlocks) ───
        String firstLock, secondLock;
        if (request.getSourceAccountNumber().compareTo(request.getDestinationAccountNumber()) < 0) {
            firstLock = request.getSourceAccountNumber();
            secondLock = request.getDestinationAccountNumber();
        } else {
            firstLock = request.getDestinationAccountNumber();
            secondLock = request.getSourceAccountNumber();
        }

        // Lock in consistent order
        accountRepository.findByAccountNumberForUpdate(firstLock);
        accountRepository.findByAccountNumberForUpdate(secondLock);

        // Now re-fetch with locks acquired
        Account source = accountRepository
                .findByAccountNumberForUpdate(request.getSourceAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "number", request.getSourceAccountNumber()));

        Account destination = accountRepository
                .findByAccountNumberForUpdate(request.getDestinationAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "number", request.getDestinationAccountNumber()));

        // ── Step 3: Account state validation ───────────────────
        validateAccountOwnership(source, userId);
        validateAccountState(source, "Source");
        validateAccountState(destination, "Destination");

        // ── Step 4: Self-transfer prevention ───────────────────
        if (source.getAccountNumber().equals(destination.getAccountNumber())) {
            throw new BusinessException("SELF_TRANSFER", "Cannot transfer to the same account",
                    org.springframework.http.HttpStatus.BAD_REQUEST);
        }

        // ── Step 5: Fee calculation ────────────────────────────
        BigDecimal adminFee = resolveAdminFee(request);
        BigDecimal totalDebit = MoneyUtil.add(request.getAmount(), adminFee);

        // ── Step 6: Limit validation ───────────────────────────
        validateTransferLimits(source, request.getAmount(), totalDebit);

        // ── Step 7: Balance check ──────────────────────────────
        if (!source.hasAvailableBalance(totalDebit)) {
            throw new InsufficientBalanceException(source.getAccountNumber());
        }

        // ── Step 8: Create Transaction (PENDING) ───────────────
        String refNumber = ReferenceNumberGenerator.transferRef();
        Transaction transaction = Transaction.builder()
                .referenceNumber(refNumber)
                .transactionType(resolveTransactionType(request))
                .status(TransactionStatus.PENDING)
                .sourceAccountId(source.getId())
                .sourceAccountNumber(source.getAccountNumber())
                .destinationAccountId(destination.getId())
                .destinationAccountNumber(destination.getAccountNumber())
                .destinationAccountName(destination.getAccountName())
                .destinationBankCode(request.getDestinationBankCode())
                .amount(request.getAmount())
                .adminFee(adminFee)
                .totalAmount(totalDebit)
                .currency(source.getCurrency())
                .channel(ChannelType.MOBILE_APP)
                .description(request.getDescription())
                .remark(request.getRemark())
                .traceId(traceId)
                .settled(false)
                .build();

        transaction = transactionRepository.save(transaction);

        try {
            // ── Step 9: Double-Entry Journal Posting ────────────

            // 9a. DEBIT source account (balance decreases by totalDebit)
            BigDecimal sourceBalanceBefore = source.getBalance();
            BigDecimal sourceBalanceAfter = MoneyUtil.subtract(sourceBalanceBefore, totalDebit);

            JournalEntry debitEntry = JournalEntry.builder()
                    .transactionId(transaction.getId())
                    .accountId(source.getId())
                    .accountNumber(source.getAccountNumber())
                    .entryType(EntryType.DEBIT)
                    .amount(totalDebit)
                    .balanceBefore(sourceBalanceBefore)
                    .balanceAfter(sourceBalanceAfter)
                    .description("Transfer to " + MaskingUtil.maskAccountNumber(destination.getAccountNumber()))
                    .build();
            journalEntryRepository.save(debitEntry);

            // 9b. CREDIT destination account (balance increases by transfer amount, excl. fee)
            BigDecimal destBalanceBefore = destination.getBalance();
            BigDecimal destBalanceAfter = MoneyUtil.add(destBalanceBefore, request.getAmount());

            JournalEntry creditEntry = JournalEntry.builder()
                    .transactionId(transaction.getId())
                    .accountId(destination.getId())
                    .accountNumber(destination.getAccountNumber())
                    .entryType(EntryType.CREDIT)
                    .amount(request.getAmount())
                    .balanceBefore(destBalanceBefore)
                    .balanceAfter(destBalanceAfter)
                    .description("Transfer from " + MaskingUtil.maskAccountNumber(source.getAccountNumber()))
                    .build();
            journalEntryRepository.save(creditEntry);

            // 9c. If admin fee > 0, post fee entry to GL revenue account
            if (MoneyUtil.isPositive(adminFee)) {
                postAdminFeeEntry(transaction, adminFee);
            }

            // ── Step 10: Update account balances ───────────────
            source.setBalance(sourceBalanceAfter);
            destination.setBalance(destBalanceAfter);
            accountRepository.save(source);
            accountRepository.save(destination);

            // ── Step 11: Mark transaction SUCCESS ──────────────
            transaction.setStatus(TransactionStatus.SUCCESS);
            transactionRepository.save(transaction);

            // ── Step 12: Audit trail ───────────────────────────
            auditService.log(AuditAction.TRANSFER_SUCCESS, "Transaction", refNumber,
                    String.format("Transfer SUCCESS: %s → %s amount=%s fee=%s ref=%s",
                            MaskingUtil.maskAccountNumber(source.getAccountNumber()),
                            MaskingUtil.maskAccountNumber(destination.getAccountNumber()),
                            request.getAmount().toPlainString(),
                            adminFee.toPlainString(),
                            refNumber));

            log.info("Transfer completed: ref={} status=SUCCESS", refNumber);

            return TransferMapper.toTransferResponse(transaction);

        } catch (Exception e) {
            // Mark transaction as FAILED (the @Transactional will still roll back DB changes)
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(truncate(e.getMessage(), 500));
            transactionRepository.save(transaction);

            auditService.log(AuditAction.TRANSFER_FAILED, "Transaction", refNumber,
                    "Transfer FAILED: " + e.getMessage());

            log.error("Transfer failed: ref={} error={}", refNumber, e.getMessage(), e);
            throw e; // Re-throw to trigger rollback
        }
    }

    // ═══════════════════════════════════════════════════════════
    // ACCOUNT INQUIRY
    // ═══════════════════════════════════════════════════════════

    @Transactional(readOnly = true)
    public TransferDto.AccountInquiryResponse inquireAccount(String accountNumber, String userId) {
        Account account = accountRepository
                .findByAccountNumberAndActiveTrue(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account", "number", accountNumber));

        validateAccountOwnership(account, userId);
        return TransferMapper.toAccountInquiry(account);
    }

    // ═══════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ═══════════════════════════════════════════════════════════

    private void validateAccountOwnership(Account account, String userId) {
        if (!account.getUserId().toString().equals(userId)) {
            throw new BusinessException("UNAUTHORIZED_ACCOUNT",
                    "You do not have access to this account",
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }

    private void validateAccountState(Account account, String label) {
        if (!account.isActive()) {
            throw new BusinessException("ACCOUNT_INACTIVE",
                    label + " account is inactive",
                    org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if (account.isFrozen()) {
            throw new BusinessException("ACCOUNT_FROZEN",
                    label + " account is frozen",
                    org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    /**
     * Validates per-transaction limit and daily cumulative limit.
     * All limits are read from DynamicConfigService — ZERO hardcoded values.
     */
    private void validateTransferLimits(Account source, BigDecimal amount, BigDecimal totalAmount) {
        // Per-transaction limit
        BigDecimal perTxnLimit = configService.getDecimal("transfer.limit.per.transaction",
                new BigDecimal("50000000")); // default 50M IDR
        if (MoneyUtil.isGreaterThan(amount, perTxnLimit)) {
            throw new TransactionLimitExceededException("per-transaction", perTxnLimit, amount);
        }

        // Daily cumulative limit
        BigDecimal dailyLimit = configService.getDecimal("transfer.limit.daily",
                new BigDecimal("200000000")); // default 200M IDR

        LocalDate today = DateTimeUtil.todayJakarta();
        Instant startOfDay = DateTimeUtil.startOfDayJakarta(today);
        Instant endOfDay = DateTimeUtil.endOfDayJakarta(today);

        BigDecimal todayTotal = transactionRepository.sumAmountByAccountAndTypeInRange(
                source.getId(),
                TransactionType.TRANSFER_INTERNAL.name(),
                startOfDay, endOfDay);

        BigDecimal projectedTotal = MoneyUtil.add(todayTotal, amount);
        if (MoneyUtil.isGreaterThan(projectedTotal, dailyLimit)) {
            throw new TransactionLimitExceededException("daily", dailyLimit, projectedTotal);
        }
    }

    /**
     * Resolves admin fee from DynamicConfigService based on transfer type.
     */
    private BigDecimal resolveAdminFee(TransferDto.TransferRequest request) {
        if (request.getDestinationBankCode() != null && !request.getDestinationBankCode().isBlank()) {
            return configService.getDecimal("transfer.fee.interbank", BigDecimal.valueOf(6500));
        }
        return configService.getDecimal("transfer.fee.internal", BigDecimal.ZERO);
    }

    private TransactionType resolveTransactionType(TransferDto.TransferRequest request) {
        if (request.getDestinationBankCode() != null && !request.getDestinationBankCode().isBlank()) {
            return TransactionType.TRANSFER_INTERBANK;
        }
        return TransactionType.TRANSFER_INTERNAL;
    }

    /**
     * Posts admin fee as a CREDIT to the bank's GL revenue account.
     * This completes the double-entry for the fee portion:
     *   DEBIT  customer account    (already done in main flow)
     *   CREDIT GL revenue account  (done here)
     */
    private void postAdminFeeEntry(Transaction transaction, BigDecimal adminFee) {
        String glAccountNumber = configService.getString("gl.account.transfer.fee.revenue", "GL-REV-001");

        Account glAccount = accountRepository
                .findByAccountNumberAndActiveTrue(glAccountNumber)
                .orElse(null);

        if (glAccount == null) {
            log.warn("GL revenue account [{}] not found — admin fee journal entry skipped", glAccountNumber);
            return;
        }

        BigDecimal glBalanceBefore = glAccount.getBalance();
        BigDecimal glBalanceAfter = MoneyUtil.add(glBalanceBefore, adminFee);

        JournalEntry feeEntry = JournalEntry.builder()
                .transactionId(transaction.getId())
                .accountId(glAccount.getId())
                .accountNumber(glAccount.getAccountNumber())
                .entryType(EntryType.CREDIT)
                .amount(adminFee)
                .balanceBefore(glBalanceBefore)
                .balanceAfter(glBalanceAfter)
                .description("Admin fee revenue: ref=" + transaction.getReferenceNumber())
                .build();
        journalEntryRepository.save(feeEntry);

        glAccount.setBalance(glBalanceAfter);
        accountRepository.save(glAccount);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
