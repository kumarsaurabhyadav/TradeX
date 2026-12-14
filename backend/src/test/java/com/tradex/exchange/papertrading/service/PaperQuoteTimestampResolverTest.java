package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;

import org.junit.jupiter.api.Test;


class PaperQuoteTimestampResolverTest {

    @Test
    void prefersFreshFeedTimestampOverOlderTradeTimestamp() {

        Instant feedTimestamp =
            Instant.parse("2026-01-05T10:00:00Z");

        Instant resolved =
            PaperQuoteTimestampResolver.resolve(
                feedTimestamp.toString(),
                "2026-01-05T09:59:00Z"
            );

        assertEquals(
            feedTimestamp,
            resolved
        );

    }


    @Test
    void fallsBackToTradeTimestampWhenFeedTimestampMissing() {

        Instant tradeTimestamp =
            Instant.parse("2026-01-05T10:00:00Z");

        Instant resolved =
            PaperQuoteTimestampResolver.resolve(
                " ",
                tradeTimestamp.toString()
            );

        assertEquals(
            tradeTimestamp,
            resolved
        );

    }


    @Test
    void rejectsMissingFeedAndTradeTimestamps() {

        assertThrows(
            IllegalArgumentException.class,
            () -> PaperQuoteTimestampResolver.resolve(
                null,
                " "
            )
        );

    }

}
