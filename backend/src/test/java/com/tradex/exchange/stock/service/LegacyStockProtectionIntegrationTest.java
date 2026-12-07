package com.tradex.exchange.stock.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.order.dto.PlaceOrderRequest;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.service.OrderService;
import com.tradex.exchange.stock.dto.UpdateStockRequest;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.service.WalletService;

class LegacyStockProtectionIntegrationTest
        extends MarketInstrumentTestSupport {

    @Autowired
    private StockService stockService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private WalletService walletService;

    private Long traderId;


    // ==========================================
    // TEST 1: BLOCK LEGACY BUY ORDER
    // ==========================================

    @Test
    void shouldRejectLegacyBuyOrderForMarketInstrument() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        createTraderFixture();

        assertOrderRejected(
            stock,
            OrderSide.BUY
        );
    }


    // ==========================================
    // TEST 2: BLOCK LEGACY SELL ORDER
    // ==========================================

    @Test
    void shouldRejectLegacySellOrderForMarketInstrument() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        createTraderFixture();

        assertOrderRejected(
            stock,
            OrderSide.SELL
        );
    }


    // ==========================================
    // TEST 3: BLOCK COMPANY NAME MODIFICATION
    // ==========================================

    @Test
    void shouldRejectMarketInstrumentNameUpdate() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> stockService.updateStock(
                    symbol,
                    new UpdateStockRequest(
                        "Modified Company Name"
                    )
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            stock.getCompanyName(),
            persistedStock.getCompanyName()
        );
    }


    // ==========================================
    // TEST 4: BLOCK STATUS MODIFICATION
    // ==========================================

    @Test
    void shouldRejectMarketInstrumentStatusUpdate() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> stockService.updateStockStatus(
                    symbol,
                    StockStatus.INACTIVE
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            StockStatus.ACTIVE,
            persistedStock.getStatus()
        );
    }


    // ==========================================
    // TEST 5: BLOCK SOFT DELETE
    // ==========================================

    @Test
    void shouldRejectMarketInstrumentDeletion() {

        Stock stock =
            registrationService.registerOrGet(symbol);

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> stockService.deleteStock(symbol)
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            StockStatus.ACTIVE,
            persistedStock.getStatus()
        );

        assertEquals(
            InstrumentSource.ANGEL_ONE,
            persistedStock.getInstrumentSource()
        );
    }


    // ==========================================
    // TEST 6: ALLOW INTERNAL STOCK UPDATE
    // ==========================================

    @Test
    void shouldAllowLegacyInternalStockUpdate() {

        Stock stock = createLegacyStock();

        stockService.updateStock(
            symbol,
            new UpdateStockRequest(
                "Updated Legacy Company"
            )
        );

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            "Updated Legacy Company",
            persistedStock.getCompanyName()
        );

        assertEquals(
            InstrumentSource.INTERNAL,
            persistedStock.getInstrumentSource()
        );
    }


    // ==========================================
    // TEST 7: ALLOW INTERNAL STATUS UPDATE
    // ==========================================

    @Test
    void shouldAllowLegacyInternalStockStatusUpdate() {

        Stock stock = createLegacyStock();

        stockService.updateStockStatus(
            symbol,
            StockStatus.HALTED
        );

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            StockStatus.HALTED,
            persistedStock.getStatus()
        );
    }


    // ==========================================
    // TEST 8: ALLOW INTERNAL SOFT DELETE
    // ==========================================

    @Test
    void shouldAllowLegacyInternalStockDeletion() {

        Stock stock = createLegacyStock();

        stockService.deleteStock(symbol);

        Stock persistedStock =
            stockRepository.findById(stock.getId())
                .orElseThrow();

        assertEquals(
            StockStatus.INACTIVE,
            persistedStock.getStatus()
        );
    }


    // ==========================================
    // TEST 9: INTERNAL PRICE CONSTRAINT
    // ==========================================

    @Test
    void shouldRejectInternalStockWithoutPrices() {

        assertThrows(
            DataIntegrityViolationException.class,
            () -> jdbcTemplate.update(
                """
                INSERT INTO stocks (
                    symbol,
                    company_name,
                    instrument_source,
                    current_price,
                    previous_close
                )
                VALUES (?, ?, 'INTERNAL', NULL, NULL)
                """,
                symbol,
                "Invalid Internal Stock"
            )
        );

        assertEquals(
            0L,
            countStocks(symbol)
        );
    }


    // ==========================================
    // TEST 10: EXTERNAL IDENTITY CONSTRAINT
    // ==========================================

    @Test
    void shouldRejectMarketInstrumentWithoutIdentity() {

        assertThrows(
            DataIntegrityViolationException.class,
            () -> jdbcTemplate.update(
                """
                INSERT INTO stocks (
                    symbol,
                    company_name,
                    instrument_source,
                    current_price,
                    previous_close
                )
                VALUES (?, ?, 'ANGEL_ONE', NULL, NULL)
                """,
                symbol,
                "Invalid Market Instrument"
            )
        );

        assertEquals(
            0L,
            countStocks(symbol)
        );
    }


    // ==========================================
    // VERIFY REJECTED ORDER SIDE EFFECTS
    // ==========================================

    private void assertOrderRejected(
        Stock stock,
        OrderSide side
    ) {

        WalletResponse before =
            walletService.getWallet(traderId);

        String clientOrderId =
            UUID.randomUUID().toString();

        PlaceOrderRequest request =
            new PlaceOrderRequest(
                clientOrderId,
                stock.getSymbol(),
                side,
                OrderType.LIMIT,
                new BigDecimal("1000.00"),
                5L
            );

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> orderService.placeOrder(
                    traderId,
                    request
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertEquals(
            "Market instruments require the paper trading engine",
            exception.getReason()
        );

        WalletResponse after =
            walletService.getWallet(traderId);

        assertEquals(
            0,
            before.availableBalance()
                .compareTo(after.availableBalance())
        );

        assertEquals(
            0,
            before.lockedBalance()
                .compareTo(after.lockedBalance())
        );

        Long orderCount =
            jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM orders
                WHERE user_id = ?
                AND client_order_id = ?
                """,
                Long.class,
                traderId,
                clientOrderId
            );

        assertEquals(0L, orderCount.longValue());

        Long ledgerCount =
            jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM ledger_entries
                WHERE wallet_id = ?
                """,
                Long.class,
                before.walletId()
            );

        assertEquals(0L, ledgerCount.longValue());
    }


    // ==========================================
    // CREATE TEMPORARY TRADER AND WALLET
    // ==========================================

    private void createTraderFixture() {

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        traderId = jdbcTemplate.queryForObject(
            """
            INSERT INTO users (
                full_name,
                email,
                password_hash,
                role,
                status
            )
            VALUES (?, ?, ?, 'TRADER', 'ACTIVE')
            RETURNING id
            """,
            Long.class,
            "Legacy Protection Test Trader",
            UUID.randomUUID() + "@test.tradex.local",
            "integration-test-only"
        );

        jdbcTemplate.update(
            """
            INSERT INTO wallets (
                user_id,
                available_balance,
                locked_balance,
                currency
            )
            VALUES (?, ?, ?, 'INR')
            """,
            traderId,
            new BigDecimal("1000000.00"),
            new BigDecimal("0.00")
        );
    }


    // ==========================================
    // CLEANUP TEMPORARY TRADER
    // ==========================================

    @AfterEach
    void cleanUpTraderFixture() {

        if (traderId == null) {

            return;
        }

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        jdbcTemplate.update(
            """
            DELETE FROM wallets
            WHERE user_id = ?
            """,
            traderId
        );

        jdbcTemplate.update(
            """
            DELETE FROM users
            WHERE id = ?
            """,
            traderId
        );
    }
}