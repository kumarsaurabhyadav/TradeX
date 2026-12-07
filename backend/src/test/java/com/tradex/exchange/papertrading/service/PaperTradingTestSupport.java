package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.BeforeEach;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.tradex.exchange.papertrading.dto.PlacePaperOrderRequest;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;

@SpringBootTest
@ActiveProfiles("test")
abstract class PaperTradingTestSupport {

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected PaperOrderPlacementService placementService;

    @Autowired
    protected PaperExecutionService executionService;

    @Autowired
    protected PaperOrderCancellationService cancellationService;

    @MockitoBean
    protected MarketSessionService marketSessionService;

    protected Long userId;

    protected Long walletId;

    protected Long stockId;

    protected String symbol;

    protected static final BigDecimal INITIAL_BALANCE =
        new BigDecimal("1000000.00");


    @BeforeEach
    void prepareFixtures() {

        String database = jdbcTemplate.queryForObject(
            "SELECT current_database()",
            String.class
        );

        assertEquals("tradex_test_db", database);

        when(marketSessionService.isMarketOpen())
            .thenReturn(true);

        when(marketSessionService.isMarketOpen(
            any(Instant.class)
        )).thenReturn(true);

        String uniqueId = UUID.randomUUID()
    .toString()
    .replace("-", "")
    .toUpperCase(java.util.Locale.ROOT);

symbol = "PT" + uniqueId.substring(0, 12);

        userId = jdbcTemplate.queryForObject(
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
            "Paper Trading Test",
            uniqueId + "@example.com",
            "test-password-hash"
        );

        walletId = jdbcTemplate.queryForObject(
            """
            INSERT INTO wallets (
                user_id,
                available_balance,
                locked_balance,
                currency
            )
            VALUES (?, ?, 0, 'INR')
            RETURNING id
            """,
            Long.class,
            userId,
            INITIAL_BALANCE
        );

        stockId = jdbcTemplate.queryForObject(
            """
            INSERT INTO stocks (
                symbol,
                company_name,
                exchange,
                symbol_token,
                trading_symbol,
                instrument_source,
                instrument_synced_at,
                status
            )
            VALUES (
                ?, ?, 'NSE', ?, ?,
                'ANGEL_ONE',
                CURRENT_TIMESTAMP,
                'ACTIVE'
            )
            RETURNING id
            """,
            Long.class,
            symbol,
            "Paper Trading Test Stock",
            symbol,
            symbol + "-EQ"
        );
    }


    protected PaperExecutionQuote quote(String price) {

        Instant now = Instant.now();

        return new PaperExecutionQuote(
            stockId,
            "NSE",
            symbol,
            new BigDecimal(price),
            PaperQuoteSource.ANGEL_ONE_REST,
            now.minusSeconds(1),
            now,
            false
        );
    }


    protected PlacePaperOrderRequest request(
        PaperOrderSide side,
        PaperOrderType type,
        String price,
        long quantity
    ) {

        return new PlacePaperOrderRequest(
            UUID.randomUUID().toString(),
            symbol,
            side,
            type,
            price == null
                ? null
                : new BigDecimal(price),
            quantity
        );
    }


    protected PaperOrder marketBuy(
        long quantity,
        String price
    ) {

        return placementService.placeOrder(
            userId,
            stockId,
            request(
                PaperOrderSide.BUY,
                PaperOrderType.MARKET,
                null,
                quantity
            ),
            quote(price)
        );
    }


    protected PaperOrder marketSell(
        long quantity,
        String price
    ) {

        return placementService.placeOrder(
            userId,
            stockId,
            request(
                PaperOrderSide.SELL,
                PaperOrderType.MARKET,
                null,
                quantity
            ),
            quote(price)
        );
    }


    protected PaperOrder limitBuy(
        long quantity,
        String price
    ) {

        return placementService.placeOrder(
            userId,
            stockId,
            request(
                PaperOrderSide.BUY,
                PaperOrderType.LIMIT,
                price,
                quantity
            ),
            null
        );
    }


    protected PaperOrder limitSell(
        long quantity,
        String price
    ) {

        return placementService.placeOrder(
            userId,
            stockId,
            request(
                PaperOrderSide.SELL,
                PaperOrderType.LIMIT,
                price,
                quantity
            ),
            null
        );
    }


    protected BigDecimal availableBalance() {

        return jdbcTemplate.queryForObject(
            """
            SELECT available_balance
            FROM wallets
            WHERE id = ?
            """,
            BigDecimal.class,
            walletId
        );
    }


    protected BigDecimal lockedBalance() {

        return jdbcTemplate.queryForObject(
            """
            SELECT locked_balance
            FROM wallets
            WHERE id = ?
            """,
            BigDecimal.class,
            walletId
        );
    }


    protected long availableShares() {

        return jdbcTemplate.queryForObject(
            """
            SELECT COALESCE(SUM(available_quantity), 0)
            FROM holdings
            WHERE user_id = ? AND stock_id = ?
            """,
            Long.class,
            userId,
            stockId
        );
    }


    protected long lockedShares() {

        return jdbcTemplate.queryForObject(
            """
            SELECT COALESCE(SUM(locked_quantity), 0)
            FROM holdings
            WHERE user_id = ? AND stock_id = ?
            """,
            Long.class,
            userId,
            stockId
        );
    }


    protected long tradeCount() {

        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM paper_trades
            WHERE user_id = ?
            """,
            Long.class,
            userId
        );
    }


    protected long orderCount() {

        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM paper_orders
            WHERE user_id = ?
            """,
            Long.class,
            userId
        );
    }


    protected String orderStatus(Long orderId) {

        return jdbcTemplate.queryForObject(
            """
            SELECT status
            FROM paper_orders
            WHERE id = ?
            """,
            String.class,
            orderId
        );
    }


    protected BigDecimal realizedPnl(Long orderId) {

        return jdbcTemplate.queryForObject(
            """
            SELECT realized_pnl
            FROM paper_trades
            WHERE order_id = ?
            """,
            BigDecimal.class,
            orderId
        );
    }


    protected void assertMoney(
        String expected,
        BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(
            0,
            new BigDecimal(expected).compareTo(actual)
        );
    }
}