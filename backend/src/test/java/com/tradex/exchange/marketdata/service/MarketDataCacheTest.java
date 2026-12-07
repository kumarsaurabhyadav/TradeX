package com.tradex.exchange.marketdata.service;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.tradex.exchange.marketdata.model.MarketTick;

class MarketDataCacheTest {

    private MarketDataPublisher publisher;

    private MarketDataCache cache;

    private static final Instant TIME =
        Instant.parse("2026-11-26T04:00:00Z");


    @BeforeEach
    void setUp() {

        publisher = mock(MarketDataPublisher.class);

        cache = new MarketDataCache(publisher);
    }


    @Test
    void shouldStoreAndPublishFirstTick() {

        MarketTick tick = createTick("1396.20", TIME);

        cache.update(tick);

        assertEquals(

            tick,

            cache.get("NSE", "2885").orElseThrow()
        );

        verify(publisher).publishTick(tick);
    }


    @Test
    void shouldReplaceOlderTick() {

        MarketTick oldTick =
            createTick("1396.20", TIME);

        MarketTick newTick =
            createTick("1398.50", TIME.plusSeconds(1));

        cache.update(oldTick);

        cache.update(newTick);

        assertEquals(

            newTick,

            cache.get("NSE", "2885").orElseThrow()
        );

        verify(publisher).publishTick(newTick);
    }


    @Test
    void shouldRejectOutOfOrderTick() {

        MarketTick newTick =
            createTick("1400.00", TIME.plusSeconds(5));

        MarketTick oldTick =
            createTick("1390.00", TIME);

        cache.update(newTick);

        cache.update(oldTick);

        assertEquals(

            newTick,

            cache.get("NSE", "2885").orElseThrow()
        );

        verify(publisher, never()).publishTick(oldTick);
    }


    @Test
    void shouldRejectDuplicateTick() {

        MarketTick tick =
            createTick("1396.20", TIME);

        cache.update(tick);

        cache.update(tick);

        verify(publisher, times(1)).publishTick(tick);
    }


    @Test
    void shouldReturnEmptyForUnknownToken() {

        assertTrue(

            cache.get("NSE", "999999").isEmpty()
        );

        verifyNoInteractions(publisher);
    }


    @Test
    void shouldClearCache() {

        cache.update(

            createTick("1396.20", TIME)
        );

        cache.clear();

        assertEquals(0, cache.size());
    }

    @Test
void shouldRemoveSubscribedInstrumentTick() {

    MarketTick tick =
        createTick("1396.20", TIME);

    cache.update(tick);

    cache.remove("NSE", "2885");

    assertTrue(
        cache.get("NSE", "2885").isEmpty()
    );

    assertEquals(0, cache.size());
}

@Test
void shouldSafelyRemoveUnknownInstrument() {

    assertDoesNotThrow(() ->

        cache.remove("NSE", "999999")
    );

    assertEquals(0, cache.size());
}


    @Test
    void shouldAcceptLaterReceivedTickWithSameExchangeTime() {

        MarketTick firstTick = new MarketTick(

            "NSE",

            "2885",

            new BigDecimal("1396.20"),

            TIME,

            TIME.plusMillis(100)
        );

        MarketTick secondTick = new MarketTick(

            "NSE",

            "2885",

            new BigDecimal("1397.00"),

            TIME,

            TIME.plusMillis(200)
        );

        cache.update(firstTick);

        cache.update(secondTick);

        assertEquals(

            secondTick,

            cache.get("NSE", "2885").orElseThrow()
        );

        verify(publisher).publishTick(secondTick);
    }


    private MarketTick createTick(

        String price,

        Instant timestamp

    ) {

        return new MarketTick(

            "NSE",

            "2885",

            new BigDecimal(price),

            timestamp,

            timestamp.plusMillis(100)
        );
    }
}