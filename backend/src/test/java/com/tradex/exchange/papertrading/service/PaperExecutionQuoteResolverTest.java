package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.dto.BatchQuoteResponse;
import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.model.MarketTick;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.marketdata.service.MarketDataCache;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.stock.model.Stock;


class PaperExecutionQuoteResolverTest {

    private MarketDataCache marketDataCache;

    private BatchMarketQuoteService batchMarketQuoteService;

    private PaperExecutionQuoteValidationService
        quoteValidationService;

    private MarketSessionService marketSessionService;

    private PaperExecutionQuoteResolver resolver;

    private Stock stock;


    @BeforeEach
    void setUp() {

        marketDataCache =
            mock(MarketDataCache.class);

        batchMarketQuoteService =
            mock(BatchMarketQuoteService.class);

        quoteValidationService =
            mock(PaperExecutionQuoteValidationService.class);

        marketSessionService =
            mock(MarketSessionService.class);

        resolver = new PaperExecutionQuoteResolver(
            marketDataCache,
            batchMarketQuoteService,
            quoteValidationService,
            marketSessionService
        );

        stock = mock(Stock.class);

        when(stock.getId()).thenReturn(1L);
        when(stock.getSymbol()).thenReturn("INFY");
        when(stock.getExchange()).thenReturn("NSE");
        when(stock.getSymbolToken()).thenReturn("123");

    }


    @Test
    void prefersFreshWebSocketQuote() {

        Instant now = Instant.now();

        MarketTick tick = new MarketTick(
            "NSE",
            "123",
            new BigDecimal("100.50"),
            now.minusSeconds(1),
            now
        );

        when(marketDataCache.get("NSE", "123"))
            .thenReturn(Optional.of(tick));

        when(quoteValidationService.validateQuote(
            eq(stock),
            any(PaperExecutionQuote.class)
        )).thenReturn(new BigDecimal("100.50"));

        PaperExecutionQuote quote =
            resolver.resolve(stock);

        assertEquals(
            PaperQuoteSource.ANGEL_ONE_WEBSOCKET,
            quote.source()
        );

        verify(batchMarketQuoteService, never())
            .getQuotes(any());

    }


    @Test
    void fallsBackToRestWhenWebSocketQuoteIsStale() {

        Instant now = Instant.now();

        MarketTick staleTick = new MarketTick(
            "NSE",
            "123",
            new BigDecimal("100.50"),
            now.minusSeconds(60),
            now.minusSeconds(60)
        );

        when(marketDataCache.get("NSE", "123"))
            .thenReturn(Optional.of(staleTick));

        when(quoteValidationService.validateQuote(
            eq(stock),
            any(PaperExecutionQuote.class)
        ))
            .thenThrow(
                new IllegalArgumentException(
                    "Stale"
                )
            )
            .thenReturn(new BigDecimal("100.50"));

        when(batchMarketQuoteService.getQuotes(
            List.of("INFY")
        )).thenReturn(
            batchResponse(
                now,
                "2026-01-05T10:00:00Z"
            )
        );

        PaperExecutionQuote quote =
            resolver.resolve(stock);

        assertEquals(
            PaperQuoteSource.ANGEL_ONE_REST,
            quote.source()
        );

    }


    @Test
    void refreshesRestCacheWhenCachedQuoteFailsValidation() {

        Instant now = Instant.now();

        when(marketDataCache.get("NSE", "123"))
            .thenReturn(Optional.empty());

        when(quoteValidationService.validateQuote(
            eq(stock),
            any(PaperExecutionQuote.class)
        ))
            .thenThrow(
                new IllegalArgumentException(
                    "Stale"
                )
            )
            .thenReturn(new BigDecimal("100.50"));

        when(batchMarketQuoteService.getQuotes(
            List.of("INFY")
        )).thenReturn(
            batchResponse(
                now,
                "2026-01-05T10:00:00Z"
            )
        );

        when(batchMarketQuoteService.refreshQuotes(
            List.of("INFY")
        )).thenReturn(
            batchResponse(
                now,
                now.toString()
            )
        );

        PaperExecutionQuote quote =
            resolver.resolve(stock);

        assertEquals(
            PaperQuoteSource.ANGEL_ONE_REST,
            quote.source()
        );

        verify(batchMarketQuoteService)
            .refreshQuotes(List.of("INFY"));

    }


    @Test
    void rejectsWhenNoValidQuoteIsAvailable() {

        when(marketDataCache.get("NSE", "123"))
            .thenReturn(Optional.empty());

        when(batchMarketQuoteService.getQuotes(
            List.of("INFY")
        )).thenReturn(
            new BatchQuoteResponse(
                List.of(),
                List.of(),
                1,
                0,
                1,
                Instant.now()
            )
        );

        when(batchMarketQuoteService.refreshQuotes(
            List.of("INFY")
        )).thenReturn(
            new BatchQuoteResponse(
                List.of(),
                List.of(),
                1,
                0,
                1,
                Instant.now()
            )
        );

        assertNull(
            resolver.resolveBatch(List.of(stock))
                .get(1L)
        );

    }


    @Test
    void returnsNoQuoteWhenProviderIsUnavailable() {

        when(marketDataCache.get("NSE", "123"))
            .thenReturn(Optional.empty());

        when(batchMarketQuoteService.getQuotes(
            List.of("INFY")
        )).thenThrow(
            new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Provider unavailable"
            )
        );

        when(batchMarketQuoteService.refreshQuotes(
            List.of("INFY")
        )).thenThrow(
            new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Provider unavailable"
            )
        );

        assertNull(
            resolver.resolveBatch(List.of(stock))
                .get(1L)
        );

    }


    private BatchQuoteResponse batchResponse(
        Instant fetchedAt,
        String feedTimestamp
    ) {

        MarketQuoteResponse quote =
            new MarketQuoteResponse(
                "NSE",
                "INFY-EQ",
                "123",
                new BigDecimal("100"),
                new BigDecimal("101"),
                new BigDecimal("99"),
                new BigDecimal("98"),
                new BigDecimal("100.50"),
                new BigDecimal("2.50"),
                new BigDecimal("2.55"),
                new BigDecimal("100"),
                1000L,
                feedTimestamp,
                "2026-01-05T09:59:00Z",
                fetchedAt
            );

        return new BatchQuoteResponse(
            List.of(quote),
            List.of(),
            1,
            1,
            0,
            fetchedAt
        );

    }

}
