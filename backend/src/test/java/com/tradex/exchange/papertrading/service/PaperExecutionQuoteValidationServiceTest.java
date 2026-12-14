package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;


class PaperExecutionQuoteValidationServiceTest {

    private static final Instant NOW =
        Instant.parse("2026-01-05T10:00:00Z");

    private static final Long STOCK_ID = 1L;

    private static final String EXCHANGE = "NSE";

    private static final String SYMBOL_TOKEN = "123";


    private MarketSessionService marketSessionService;

    private PaperExecutionQuoteValidationService service;

    private Stock stock;


    @BeforeEach
    void setUp() {

        marketSessionService = mock(
            MarketSessionService.class
        );

        service =
            new PaperExecutionQuoteValidationService(
                marketSessionService,
                new PaperOrderValidationService()
            );

        stock = mock(Stock.class);

        when(stock.getId()).thenReturn(STOCK_ID);
        when(stock.getExchange()).thenReturn(EXCHANGE);
        when(stock.getSymbolToken())
            .thenReturn(SYMBOL_TOKEN);
        when(stock.isMarketInstrument()).thenReturn(true);
        when(stock.getStatus()).thenReturn(StockStatus.ACTIVE);
        when(marketSessionService.isMarketOpen(NOW))
            .thenReturn(true);

    }


    @Test
    void acceptsQuoteAtMaximumAllowedAge() {

        PaperExecutionQuote quote = quote(
            NOW.minusSeconds(15),
            NOW.minusSeconds(15),
            false
        );

        assertEquals(
            new BigDecimal("100.00"),
            service.validateQuote(stock, quote, NOW)
        );

    }


    @Test
    void rejectsExpiredQuote() {

        PaperExecutionQuote quote = quote(
            NOW.minusSeconds(16),
            NOW.minusSeconds(16),
            false
        );

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> service.validateQuote(
                    stock,
                    quote,
                    NOW
                )
            );

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            exception.getStatusCode()
        );

    }


    @Test
    void rejectsStaleQuote() {

        PaperExecutionQuote quote = quote(
            NOW.minusSeconds(5),
            NOW.minusSeconds(5),
            true
        );

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> service.validateQuote(
                    stock,
                    quote,
                    NOW
                )
            );

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            exception.getStatusCode()
        );

    }


    @Test
    void rejectsInstrumentIdentityMismatch() {

        PaperExecutionQuote quote =
            new PaperExecutionQuote(
                STOCK_ID,
                "BSE",
                SYMBOL_TOKEN,
                new BigDecimal("100.00"),
                PaperQuoteSource.ANGEL_ONE_REST,
                NOW.minusSeconds(5),
                NOW.minusSeconds(5),
                false
            );

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateQuote(
                stock,
                quote,
                NOW
            )
        );

    }


    @Test
    void rejectsFutureTimestamp() {

        PaperExecutionQuote quote = quote(
            NOW.plusSeconds(1),
            NOW.plusSeconds(1),
            false
        );

        assertThrows(
            ResponseStatusException.class,
            () -> service.validateQuote(
                stock,
                quote,
                NOW
            )
        );

    }


    private PaperExecutionQuote quote(
        Instant marketTimestamp,
        Instant receivedAt,
        boolean stale
    ) {

        return new PaperExecutionQuote(
            STOCK_ID,
            EXCHANGE,
            SYMBOL_TOKEN,
            new BigDecimal("100.00"),
            PaperQuoteSource.ANGEL_ONE_REST,
            marketTimestamp,
            receivedAt,
            stale
        );

    }

}
