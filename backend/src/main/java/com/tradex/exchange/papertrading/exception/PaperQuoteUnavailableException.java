package com.tradex.exchange.papertrading.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


public class PaperQuoteUnavailableException
    extends ResponseStatusException {

    public static final String CODE =
        "QUOTE_VALIDATION_FAILED";

    public static final String OUTCOME =
        "CONFIRMED";


    public PaperQuoteUnavailableException(String reason) {

        super(
            HttpStatus.SERVICE_UNAVAILABLE,
            reason
        );

    }

}
