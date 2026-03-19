package com.d2y.bank.features.transactions.transfer.mapper;

import com.d2y.bank.features.transactions.transfer.domain.Account;
import com.d2y.bank.features.transactions.transfer.domain.Transaction;
import com.d2y.bank.features.transactions.transfer.dto.TransferDto;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TransferMapper {

    public static TransferDto.TransferResponse toTransferResponse(Transaction txn) {
        return TransferDto.TransferResponse.builder()
                .referenceNumber(txn.getReferenceNumber())
                .transactionType(txn.getTransactionType().name())
                .status(txn.getStatus().name())
                .sourceAccountNumber(txn.getSourceAccountNumber())
                .destinationAccountNumber(txn.getDestinationAccountNumber())
                .destinationAccountName(txn.getDestinationAccountName())
                .amount(txn.getAmount())
                .adminFee(txn.getAdminFee())
                .totalAmount(txn.getTotalAmount())
                .currency(txn.getCurrency().name())
                .description(txn.getDescription())
                .transactionDate(txn.getCreatedAt())
                .build();
    }

    public static TransferDto.AccountInquiryResponse toAccountInquiry(Account account) {
        return TransferDto.AccountInquiryResponse.builder()
                .accountNumber(account.getAccountNumber())
                .accountName(account.getAccountName())
                .accountType(account.getAccountType().name())
                .currency(account.getCurrency().name())
                .availableBalance(account.getAvailableBalance())
                .build();
    }

    public static TransferDto.TransferInquiryResponse toTransferInquiry(
            Account source, Account destination,
            java.math.BigDecimal amount, java.math.BigDecimal adminFee,
            boolean eligible, String message) {

        java.math.BigDecimal total = amount.add(adminFee);
        return TransferDto.TransferInquiryResponse.builder()
                .sourceAccountNumber(source.getAccountNumber())
                .sourceAccountName(source.getAccountName())
                .destinationAccountNumber(destination.getAccountNumber())
                .destinationAccountName(destination.getAccountName())
                .amount(amount)
                .adminFee(adminFee)
                .totalAmount(total)
                .currency(source.getCurrency().name())
                .eligible(eligible)
                .message(message)
                .build();
    }
}
