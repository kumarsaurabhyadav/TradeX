package com.tradex.exchange.stock.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.marketdata.service.InstrumentService;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

@SpringBootTest
@ActiveProfiles("test")
abstract class MarketInstrumentTestSupport {

    @Autowired
    protected MarketInstrumentRegistrationService
        registrationService;

    @Autowired
    protected StockRepository stockRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected InstrumentService instrumentService;

    protected String symbol;
    protected String secondSymbol;

    protected String symbolToken;
    protected String secondSymbolToken;

    protected String fixturePrefix;

    protected InstrumentMaster instrument;
    protected InstrumentMaster secondInstrument;

    private boolean testDatabaseVerified;


    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUpRegistryFixtures() {

        testDatabaseVerified = false;

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        testDatabaseVerified = true;

        String uniqueId = UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 12)
            .toUpperCase(Locale.ROOT);

        fixturePrefix = "REG" + uniqueId;

        symbol = fixturePrefix + "A";

        secondSymbol = fixturePrefix + "B";

        symbolToken = uniqueId + "01";

        secondSymbolToken = uniqueId + "02";

        instrument = new InstrumentMaster(
            symbolToken,
            symbol + "-EQ",
            "Registry Test Company A",
            "NSE"
        );

        secondInstrument = new InstrumentMaster(
            secondSymbolToken,
            secondSymbol + "-EQ",
            "Registry Test Company B",
            "NSE"
        );

        configureInstrumentMock();
    }


    // ==========================================
    // MOCK INSTRUMENT RESOLUTION
    // ==========================================

    private void configureInstrumentMock() {

        when(instrumentService.resolve(anyString()))
            .thenAnswer(invocation -> {

                String requestedSymbol =
                    invocation.getArgument(0);

                if (requestedSymbol.isBlank()) {

                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Stock symbol is required"
                    );
                }

                String normalized =
                    requestedSymbol.trim()
                        .toUpperCase(Locale.ROOT);

                if (!normalized.endsWith("-EQ")) {

                    normalized += "-EQ";
                }

                if (normalized.equals(instrument.symbol())) {

                    return instrument;
                }

                if (normalized.equals(
                        secondInstrument.symbol())) {

                    return secondInstrument;
                }

                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Instrument not found: "
                        + requestedSymbol
                );
            });
    }


    // ==========================================
    // CREATE LEGACY INTERNAL STOCK
    // ==========================================

    protected Stock createLegacyStock() {

        Stock stock = new Stock();

        stock.setSymbol(symbol);

        stock.setCompanyName(
            "Legacy Registry Test Stock"
        );

        stock.setInstrumentSource(
            InstrumentSource.INTERNAL
        );

        stock.setCurrentPrice(
            new BigDecimal("1000.00")
        );

        stock.setPreviousClose(
            new BigDecimal("990.00")
        );

        stock.setTotalVolume(0L);

        stock.setStatus(StockStatus.ACTIVE);

        return stockRepository.saveAndFlush(stock);
    }


    // ==========================================
    // COUNT STOCKS BY SYMBOL
    // ==========================================

    protected long countStocks(String stockSymbol) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM stocks
            WHERE symbol = ?
            """,
            Long.class,
            stockSymbol
        );

        return count == null ? 0L : count;
    }


    // ==========================================
    // COUNT STOCKS BY EXCHANGE AND TOKEN
    // ==========================================

    protected long countByToken(String token) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM stocks
            WHERE exchange = ?
            AND symbol_token = ?
            """,
            Long.class,
            "NSE",
            token
        );

        return count == null ? 0L : count;
    }


    // ==========================================
    // CLEANUP TEST FIXTURES
    // ==========================================

    @AfterEach
    void cleanUpRegistryFixtures() {

        if (!testDatabaseVerified
                || fixturePrefix == null) {

            return;
        }

        jdbcTemplate.update(
            """
            DELETE FROM stocks
            WHERE symbol IN (?, ?)
            """,
            symbol,
            secondSymbol
        );
    }
}