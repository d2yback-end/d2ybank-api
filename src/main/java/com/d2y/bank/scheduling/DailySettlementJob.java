package com.d2y.bank.scheduling;

import com.d2y.bank.common.enums.TransactionStatus;
import com.d2y.bank.common.utils.DateTimeUtil;
import com.d2y.bank.features.transactions.transfer.domain.Transaction;
import com.d2y.bank.features.transactions.transfer.repository.TransactionRepository;
import com.d2y.bank.monitoring.audit.AuditAction;
import com.d2y.bank.monitoring.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Daily Settlement Job.
 *
 * Runs at 23:55 WIB (16:55 UTC) every day.
 * Marks all successful, unsettled transactions from the current day as SETTLED.
 *
 * In production, this would integrate with the core banking settlement engine
 * and national payment network (BI-FAST, RTGS, SKN).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailySettlementJob {

    private final TransactionRepository transactionRepository;
    private final AuditService auditService;

    @Scheduled(cron = "0 55 16 * * ?") // 23:55 WIB = 16:55 UTC
    @Transactional
    public void runDailySettlement() {
        String batchId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("traceId", "SETTLEMENT-" + batchId);
        MDC.put("userId", "SYSTEM");

        log.info("═══ Daily Settlement Job STARTED [batch={}] ═══", batchId);

        try {
            LocalDate today = DateTimeUtil.todayJakarta();
            Instant startOfDay = DateTimeUtil.startOfDayJakarta(today);
            Instant endOfDay = DateTimeUtil.endOfDayJakarta(today);

            List<Transaction> pendingSettlement = transactionRepository.findPendingSettlement(
                    TransactionStatus.SUCCESS, startOfDay, endOfDay);

            log.info("Found {} transactions pending settlement for {}", pendingSettlement.size(), today);

            int settledCount = 0;
            int failedCount = 0;

            for (Transaction txn : pendingSettlement) {
                try {
                    txn.setSettled(true);
                    txn.setSettledAt(Instant.now());
                    txn.setStatus(TransactionStatus.SETTLED);
                    transactionRepository.save(txn);
                    settledCount++;
                } catch (Exception e) {
                    failedCount++;
                    log.error("Settlement failed for ref [{}]: {}", txn.getReferenceNumber(), e.getMessage());
                }
            }

            String summary = String.format(
                    "Settlement batch=%s date=%s total=%d settled=%d failed=%d",
                    batchId, today, pendingSettlement.size(), settledCount, failedCount);

            log.info("═══ Daily Settlement Job COMPLETED: {} ═══", summary);

            auditService.log(AuditAction.SETTLEMENT_RUN, "Settlement", batchId, summary);

        } catch (Exception e) {
            log.error("═══ Daily Settlement Job FAILED: {} ═══", e.getMessage(), e);
            auditService.log(AuditAction.SETTLEMENT_RUN, "Settlement", batchId,
                    "Settlement FAILED: " + e.getMessage());
        } finally {
            MDC.clear();
        }
    }
}
