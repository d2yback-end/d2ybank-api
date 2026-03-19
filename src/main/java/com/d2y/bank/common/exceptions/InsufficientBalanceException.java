package com.d2y.bank.common.exceptions;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends BusinessException {

    public InsufficientBalanceException(String accountNumber) {
        super("INSUFFICIENT_BALANCE",
                String.format("Insufficient balance for account: %s", maskAccount(accountNumber)),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }

    private static String maskAccount(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 6) {
            return "****";
        }
        return accountNumber.substring(0, 3) + "****" + accountNumber.substring(accountNumber.length() - 3);
    }
}
