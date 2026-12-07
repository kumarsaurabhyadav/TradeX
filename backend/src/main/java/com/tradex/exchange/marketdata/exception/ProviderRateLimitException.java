package com.tradex.exchange.marketdata.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ProviderRateLimitException
    extends ResponseStatusException {

    public ProviderRateLimitException(String message) {

        super(
            HttpStatus.TOO_MANY_REQUESTS,
            message
        );
    }

    public ProviderRateLimitException(
        String message,
        Throwable cause
    ) {

        super(
            HttpStatus.TOO_MANY_REQUESTS,
            message,
            cause
        );
    }
}