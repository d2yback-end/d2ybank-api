package com.d2y.bank.common.enums;

public enum TransactionStatus {

    PENDING,
    PROCESSING,
    SUCCESS,
    FAILED,
    REVERSED,
    EXPIRED,
    SETTLED;

    public boolean isTerminal() {
        return this == SUCCESS || this == FAILED || this == REVERSED || this == EXPIRED;
    }

    public boolean isReversible() {
        return this == SUCCESS;
    }
}
