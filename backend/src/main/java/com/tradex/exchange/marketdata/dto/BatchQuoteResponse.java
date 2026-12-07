package com.tradex.exchange.marketdata.dto;

import java.time.Instant;
import java.util.List;

public record BatchQuoteResponse(

    List<MarketQuoteResponse> quotes,

    List<UnavailableQuote> unavailable,

    int requestedCount,

    int fetchedCount,

    int unavailableCount,

    Instant fetchedAt

) {

    public BatchQuoteResponse {

        quotes = List.copyOf(quotes);

        unavailable = List.copyOf(unavailable);
    }
}