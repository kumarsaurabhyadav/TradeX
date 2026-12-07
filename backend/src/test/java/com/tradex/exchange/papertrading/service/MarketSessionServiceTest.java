package com.tradex.exchange.papertrading.service;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class MarketSessionServiceTest {

    private final MarketSessionService service =
        new MarketSessionService();


    @Test
    void shouldAllowTradingDuringWeekdaySession() {

        assertTrue(
            service.isMarketOpen(
                Instant.parse("2026-12-04T05:30:00Z")
            )
        );
    }


    @Test
    void shouldRejectTradingBeforeMarketOpen() {

        assertFalse(
            service.isMarketOpen(
                Instant.parse("2026-12-04T03:30:00Z")
            )
        );
    }


    @Test
    void shouldRejectTradingAfterMarketClose() {

        assertFalse(
            service.isMarketOpen(
                Instant.parse("2026-12-04T11:00:00Z")
            )
        );
    }


    @Test
    void shouldRejectSaturdayTrading() {

        assertFalse(
            service.isMarketOpen(
                Instant.parse("2026-12-05T05:30:00Z")
            )
        );
    }


    @Test
    void shouldRejectSundayTrading() {

        assertFalse(
            service.isMarketOpen(
                Instant.parse("2026-12-06T05:30:00Z")
            )
        );
    }


    @Test
    void shouldAllowTradingAtOpeningTime() {

        assertTrue(
            service.isMarketOpen(
                Instant.parse("2026-12-04T03:45:00Z")
            )
        );
    }


    @Test
    void shouldRejectTradingAtClosingTime() {

        assertFalse(
            service.isMarketOpen(
                Instant.parse("2026-12-04T10:00:00Z")
            )
        );
    }
}