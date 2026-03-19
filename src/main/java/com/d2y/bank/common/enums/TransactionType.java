package com.d2y.bank.common.enums;

public enum TransactionType {

    TRANSFER_INTERNAL,
    TRANSFER_INTERBANK,
    TRANSFER_VALAS,
    PAYMENT_BILLER,
    PAYMENT_VA,
    TOPUP_EWALLET,
    TOPUP_PULSA,
    TOPUP_PLN,
    CASH_DEPOSIT,
    CASH_WITHDRAWAL,
    QRIS_PAYMENT,
    ADMIN_FEE,
    INTEREST_CREDIT,
    REVERSAL;

    public boolean isDebitFromCustomer() {
        return this == TRANSFER_INTERNAL || this == TRANSFER_INTERBANK
                || this == TRANSFER_VALAS || this == PAYMENT_BILLER
                || this == PAYMENT_VA || this == TOPUP_EWALLET
                || this == TOPUP_PULSA || this == TOPUP_PLN
                || this == CASH_WITHDRAWAL || this == QRIS_PAYMENT
                || this == ADMIN_FEE;
    }
}
