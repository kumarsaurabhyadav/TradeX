package com.tradex.exchange.papertrading.model;

import java.math.BigDecimal;
import java.time.Instant;

public record PaperExecutionQuote(

    Long stockId,

    String exchange,

    String symbolToken,

    BigDecimal price,

    PaperQuoteSource source,

    Instant marketTimestamp,

    Instant receivedAt,

    boolean stale

) {}