package com.d2y.bank.common.exceptions;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

public class TransactionLimitExceededException extends BusinessException {

    public TransactionLimitExceededException(String limitType, BigDecimal limit, BigDecimal requested) {
        super("LIMIT_EXCEEDED",
                String.format("Transaction exceeds %s limit. Max: %s, Requested: %s",
                        limitType, limit.toPlainString(), requested.toPlainString()),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
