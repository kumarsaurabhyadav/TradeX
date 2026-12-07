package com.tradex.exchange.marketdata.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;

class MarketQuoteCacheTest {

    private MarketQuoteCache cache;


    @BeforeEach
    void setUp() {

        cache = new MarketQuoteCache();
    }


    @Test
    void shouldReturnNullForMissingQuote() {

        assertNull(

            cache.getFresh("NSE", "2885")
        );
    }


    @Test
    void shouldStoreAndReturnFreshQuote() {

        MarketQuoteResponse quote =
            createQuote("NSE", "2885");

        cache.put(quote);

        MarketQuoteResponse result =
            cache.getFresh("NSE", "2885");

        assertNotNull(result);

        assertEquals(quote, result);

        assertFalse(result.stale());
    }


    @Test
    void shouldReturnStaleQuoteWithFlag() {

        MarketQuoteResponse quote =
            createQuote("NSE", "2885");

        cache.put(quote);

        MarketQuoteResponse result =
            cache.getStale("NSE", "2885");

        assertNotNull(result);

        assertTrue(result.stale());
    }


    @Test
    void shouldPreserveOriginalFetchTimestamp() {

        MarketQuoteResponse quote =
            createQuote("NSE", "2885");

        cache.put(quote);

        MarketQuoteResponse stale =
            cache.getStale("NSE", "2885");

        assertEquals(

            quote.fetchedAt(),

            stale.fetchedAt()
        );
    }


    @Test
    void shouldNotCacheStaleQuoteAgain() {

        MarketQuoteResponse quote =
            createQuote("NSE", "2885").asStale();

        cache.put(quote);

        assertNull(

            cache.getFresh("NSE", "2885")
        );

        assertNull(

            cache.getStale("NSE", "2885")
        );
    }


    @Test
    void shouldSeparateDifferentExchanges() {

        cache.put(createQuote("NSE", "2885"));

        assertNotNull(

            cache.getFresh("NSE", "2885")
        );

        assertNull(

            cache.getFresh("BSE", "2885")
        );
    }


    @Test
    void shouldSeparateDifferentInstrumentTokens() {

        cache.put(createQuote("NSE", "2885"));

        assertNull(

            cache.getFresh("NSE", "11536")
        );
    }


    @Test
    void shouldInvalidateBothCaches() {

        cache.put(createQuote("NSE", "2885"));

        cache.invalidate("NSE", "2885");

        assertNull(

            cache.getFresh("NSE", "2885")
        );

        assertNull(

            cache.getStale("NSE", "2885")
        );
    }


    @Test
    void shouldInvalidateAllQuotes() {

        cache.put(createQuote("NSE", "2885"));

        cache.put(createQuote("NSE", "11536"));

        cache.invalidateAll();

        assertEquals(0, cache.getFreshCacheSize());

        assertEquals(0, cache.getStaleCacheSize());
    }


    @Test
    void shouldRecordCacheStatistics() {

        cache.put(createQuote("NSE", "2885"));

        cache.getFresh("NSE", "2885");

        cache.getFresh("NSE", "9999");

        assertEquals(

            1,

            cache.getFreshCacheStats().hitCount()
        );

        assertEquals(

            1,

            cache.getFreshCacheStats().missCount()
        );
    }


    @Test
    void shouldRetainStaleQuoteAfterFreshExpiry() {

        MarketQuoteCache shortLivedCache =
            new MarketQuoteCache(

                Duration.ZERO,

                Duration.ofMinutes(1)
            );


        shortLivedCache.put(

            createQuote("NSE", "2885")
        );


        assertNull(

            shortLivedCache.getFresh("NSE", "2885")
        );


        assertNotNull(

            shortLivedCache.getStale("NSE", "2885")
        );
    }


    private MarketQuoteResponse createQuote(

        String exchange,

        String token

    ) {

        return new MarketQuoteResponse(

            exchange,

            "TEST-EQ",

            token,

            new BigDecimal("100.00"),

            new BigDecimal("110.00"),

            new BigDecimal("95.00"),

            new BigDecimal("100.00"),

            new BigDecimal("105.00"),

            new BigDecimal("5.00"),

            new BigDecimal("5.00"),

            new BigDecimal("102.50"),

            10000L,

            null,

            null,

            Instant.now()
        );
    }
}