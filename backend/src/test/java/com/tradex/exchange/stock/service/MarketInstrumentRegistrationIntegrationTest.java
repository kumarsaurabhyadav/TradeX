package com.tradex.exchange.stock.service;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

class MarketInstrumentRegistrationIntegrationTest
        extends MarketInstrumentTestSupport {


    // ==========================================
    // TEST 1: SUCCESSFUL REGISTRATION
    // ==========================================

    @Test
    void shouldRegisterValidMarketInstrument() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        assertNotNull(stock.getId());

        assertEquals(symbol, stock.getSymbol());

        assertEquals(
            "Registry Test Company A",
            stock.getCompanyName()
        );

        assertEquals("NSE", stock.getExchange());

        assertEquals(
            symbolToken,
            stock.getSymbolToken()
        );

        assertEquals(
            symbol + "-EQ",
            stock.getTradingSymbol()
        );

        assertEquals(
            InstrumentSource.ANGEL_ONE,
            stock.getInstrumentSource()
        );

        assertEquals(
            StockStatus.ACTIVE,
            stock.getStatus()
        );

        assertNotNull(
            stock.getInstrumentSyncedAt()
        );

        assertNotNull(stock.getCreatedAt());

        assertTrue(stock.isMarketInstrument());

        assertEquals(1L, countStocks(symbol));
    }


    // ==========================================
    // TEST 2: DUPLICATE REGISTRATION
    // ==========================================

    @Test
    void shouldReturnExistingRegisteredInstrument() {

        Stock first =
            registrationService.registerOrGet(symbol);

        Stock second =
            registrationService.registerOrGet(symbol);

        assertEquals(
            first.getId(),
            second.getId()
        );

        assertEquals(
            first.getCreatedAt(),
            second.getCreatedAt()
        );

        assertEquals(1L, countStocks(symbol));

        assertEquals(1L, countByToken(symbolToken));
    }


    @Test
    void shouldRejectDuplicateAdministrativeRegistration() {

        registrationService.registerNew(symbol);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService.registerNew(symbol)
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

    }


    // ==========================================
    // TEST 3: LOWERCASE SYMBOL
    // ==========================================

    @Test
    void shouldRegisterCaseInsensitiveSymbol() {

        Stock first =
            registrationService.registerOrGet(symbol);

        Stock second =
            registrationService.registerOrGet(
                symbol.toLowerCase(Locale.ROOT)
            );

        assertEquals(
            first.getId(),
            second.getId()
        );

        assertEquals(symbol, second.getSymbol());

        assertEquals(1L, countStocks(symbol));
    }


    // ==========================================
    // TEST 4: TRADING SYMBOL NORMALIZATION
    // ==========================================

    @Test
    void shouldNormalizeTradingSymbol() {

        Stock first =
            registrationService.registerOrGet(symbol);

        Stock second =
            registrationService.registerOrGet(
                symbol + "-EQ"
            );

        assertEquals(
            first.getId(),
            second.getId()
        );

        assertEquals(symbol, second.getSymbol());

        assertEquals(1L, countStocks(symbol));
    }


    // ==========================================
    // TEST 5: UNKNOWN INSTRUMENT
    // ==========================================

    @Test
    void shouldRejectUnknownInstrument() {

        String invalidSymbol =
            fixturePrefix + "X";

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(invalidSymbol)
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatusCode()
        );

        assertEquals(
            0L,
            countStocks(invalidSymbol)
        );
    }


    // ==========================================
    // TEST 6: LEGACY SYMBOL CONFLICT
    // ==========================================

    @Test
    void shouldRejectLegacyInternalStockConflict() {

        Stock legacyStock = createLegacyStock();

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(symbol)
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        Stock persistedStock = stockRepository
            .findBySymbol(symbol)
            .orElseThrow();

        assertEquals(
            legacyStock.getId(),
            persistedStock.getId()
        );

        assertEquals(
            InstrumentSource.INTERNAL,
            persistedStock.getInstrumentSource()
        );

        assertNotNull(
            persistedStock.getCurrentPrice()
        );

        assertEquals(1L, countStocks(symbol));
    }


    // ==========================================
    // TEST 7: NULL MARKET PRICE FIELDS
    // ==========================================

    @Test
    void shouldRegisterWithoutDummyMarketPrices() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        Stock persistedStock = stockRepository
            .findById(stock.getId())
            .orElseThrow();

        assertNull(
            persistedStock.getCurrentPrice()
        );

        assertNull(
            persistedStock.getPreviousClose()
        );

        assertEquals(
            0L,
            persistedStock.getTotalVolume()
        );
    }


    // ==========================================
    // TEST 8: GET REGISTERED INSTRUMENT
    // ==========================================

    @Test
    void shouldRetrieveRegisteredInstrument() {

        Stock registered =
            registrationService.registerOrGet(symbol);

        Stock retrieved =
            registrationService
                .getRegisteredInstrument(symbol);

        assertEquals(
            registered.getId(),
            retrieved.getId()
        );

        assertEquals(
            registered.getSymbolToken(),
            retrieved.getSymbolToken()
        );
    }


    // ==========================================
    // TEST 9: GET UNREGISTERED INSTRUMENT
    // ==========================================

    @Test
    void shouldRejectUnregisteredInstrumentLookup() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .getRegisteredInstrument(symbol)
            );

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatusCode()
        );
    }


    // ==========================================
    // TEST 10: LIST REGISTERED INSTRUMENTS
    // ==========================================

    @Test
    void shouldListOnlyMarketInstruments() {

        Stock registered =
            registrationService.registerOrGet(symbol);

        List<Stock> stocks =
            registrationService
                .getRegisteredInstruments();

        assertTrue(
            stocks.stream()
                .anyMatch(stock ->
                    registered.getId()
                        .equals(stock.getId())
                )
        );

        assertTrue(
            stocks.stream()
                .allMatch(stock ->
                    stock.getInstrumentSource()
                        == InstrumentSource.ANGEL_ONE
                )
        );
    }


    // ==========================================
    // TEST 11: UNSUPPORTED EXCHANGE
    // ==========================================

    @Test
    void shouldRejectUnsupportedExchange() {

        InstrumentMaster invalidInstrument =
            new InstrumentMaster(
                symbolToken,
                symbol + "-EQ",
                "Unsupported Exchange",
                "BSE"
            );

        when(instrumentService.resolve(symbol))
            .thenReturn(invalidInstrument);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(symbol)
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        assertEquals(0L, countStocks(symbol));
    }


    // ==========================================
    // TEST 12: UNSUPPORTED INSTRUMENT TYPE
    // ==========================================

    @Test
    void shouldRejectNonEquityInstrument() {

        InstrumentMaster invalidInstrument =
            new InstrumentMaster(
                symbolToken,
                symbol + "-FUT",
                "Unsupported Instrument",
                "NSE"
            );

        when(instrumentService.resolve(symbol))
            .thenReturn(invalidInstrument);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(symbol)
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        assertEquals(0L, countStocks(symbol));
    }


    // ==========================================
    // TEST 13: BLANK TOKEN
    // ==========================================

    @Test
    void shouldRejectBlankInstrumentToken() {

        InstrumentMaster invalidInstrument =
            new InstrumentMaster(
                "",
                symbol + "-EQ",
                "Invalid Token",
                "NSE"
            );

        when(instrumentService.resolve(symbol))
            .thenReturn(invalidInstrument);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(symbol)
            );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatusCode()
        );

        assertEquals(0L, countStocks(symbol));
    }


    // ==========================================
    // TEST 14: TOKEN IDENTITY CONFLICT
    // ==========================================

    @Test
    void shouldRejectConflictingInstrumentIdentity() {

        Stock registered =
            registrationService.registerOrGet(symbol);

        InstrumentMaster conflictingInstrument =
            new InstrumentMaster(
                symbolToken,
                secondSymbol + "-EQ",
                "Conflicting Instrument",
                "NSE"
            );

        when(instrumentService.resolve(secondSymbol))
            .thenReturn(conflictingInstrument);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> registrationService
                    .registerOrGet(secondSymbol)
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(
            registered.getId(),
            stockRepository.findBySymbol(symbol)
                .orElseThrow()
                .getId()
        );

        assertEquals(1L, countByToken(symbolToken));

        assertEquals(0L, countStocks(secondSymbol));
    }
}