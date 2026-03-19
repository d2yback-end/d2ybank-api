package com.d2y.bank.common.exceptions;

import org.springframework.http.HttpStatus;

public class RateLimitExceededException extends BusinessException {

    public RateLimitExceededException() {
        super("RATE_LIMITED", "Too many requests. Please try again later.", HttpStatus.TOO_MANY_REQUESTS);
    }

    public RateLimitExceededException(long retryAfterSeconds) {
        super("RATE_LIMITED",
                String.format("Too many requests. Retry after %d seconds.", retryAfterSeconds),
                HttpStatus.TOO_MANY_REQUESTS);
    }
}
