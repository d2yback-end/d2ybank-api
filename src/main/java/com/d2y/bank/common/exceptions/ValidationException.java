package com.d2y.bank.common.exceptions;

import org.springframework.http.HttpStatus;

public class ValidationException extends BusinessException {

    public ValidationException(String message) {
        super("VALIDATION_ERROR", message, HttpStatus.BAD_REQUEST);
    }

    public ValidationException(String field, String message) {
        super("VALIDATION_ERROR", String.format("Validation failed on [%s]: %s", field, message), HttpStatus.BAD_REQUEST);
    }
}
