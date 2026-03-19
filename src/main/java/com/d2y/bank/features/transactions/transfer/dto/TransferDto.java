package com.d2y.bank.features.transactions.transfer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

public final class TransferDto {

    private TransferDto() {}

    // ═══════════════════════════════════════════════════════════
    // TRANSFER REQUEST
    // ═══════════════════════════════════════════════════════════

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferRequest {

        @NotBlank(message = "Source account number is required")
        private String sourceAccountNumber;

        @NotBlank(message = "Destination account number is required")
        private String destinationAccountNumber;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Transfer amount must be at least 1")
        private BigDecimal amount;

        private String description;

        private String remark;

        /** Optional: for interbank transfers */
        private String destinationBankCode;
    }

    // ═══════════════════════════════════════════════════════════
    // TRANSFER RESPONSE
    // ═══════════════════════════════════════════════════════════

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferResponse {
        private String referenceNumber;
        private String transactionType;
        private String status;
        private String sourceAccountNumber;
        private String destinationAccountNumber;
        private String destinationAccountName;
        private BigDecimal amount;
        private BigDecimal adminFee;
        private BigDecimal totalAmount;
        private String currency;
        private String description;
        private Instant transactionDate;
    }

    // ═══════════════════════════════════════════════════════════
    // ACCOUNT INQUIRY
    // ═══════════════════════════════════════════════════════════

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountInquiryResponse {
        private String accountNumber;
        private String accountName;
        private String accountType;
        private String currency;
        private BigDecimal availableBalance;
    }

    // ═══════════════════════════════════════════════════════════
    // TRANSFER INQUIRY (Pre-transfer validation)
    // ═══════════════════════════════════════════════════════════

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransferInquiryResponse {
        private String sourceAccountNumber;
        private String sourceAccountName;
        private String destinationAccountNumber;
        private String destinationAccountName;
        private BigDecimal amount;
        private BigDecimal adminFee;
        private BigDecimal totalAmount;
        private String currency;
        private boolean eligible;
        private String message;
    }
}
