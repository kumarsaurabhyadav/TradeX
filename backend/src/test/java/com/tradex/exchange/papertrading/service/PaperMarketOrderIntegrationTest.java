package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderType;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;

class PaperMarketOrderIntegrationTest
    extends PaperTradingTestSupport {


    @Test
    void shouldExecuteMarketBuy() {

        PaperOrder order = marketBuy(10L, "1000.00");

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertMoney("990000.00", availableBalance());

        assertMoney("0.00", lockedBalance());

        assertEquals(10L, availableShares());

        assertEquals(0L, lockedShares());

        assertEquals(1L, tradeCount());
    }


    @Test
    void shouldExecuteMarketSell() {

        marketBuy(10L, "1000.00");

        PaperOrder sell = marketSell(5L, "1200.00");

        assertEquals(
            "FILLED",
            orderStatus(sell.getId())
        );

        assertMoney("996000.00", availableBalance());

        assertEquals(5L, availableShares());

        assertMoney(
            "1000.00",
            realizedPnl(sell.getId())
        );

        assertEquals(2L, tradeCount());
    }


    @Test
    void shouldCalculateRealizedLoss() {

        marketBuy(10L, "1000.00");

        PaperOrder sell = marketSell(5L, "800.00");

        assertMoney(
            "-1000.00",
            realizedPnl(sell.getId())
        );

        assertMoney("994000.00", availableBalance());

        assertEquals(5L, availableShares());
    }


    @Test
    void shouldCalculateWeightedAveragePrice() {

        marketBuy(10L, "1000.00");

        marketBuy(20L, "1150.00");

        BigDecimal averagePrice =
            jdbcTemplate.queryForObject(
                """
                SELECT average_buy_price
                FROM holdings
                WHERE user_id = ?
                  AND stock_id = ?
                """,
                BigDecimal.class,
                userId,
                stockId
            );

        assertMoney("1100.0000", averagePrice);

        assertEquals(30L, availableShares());

        assertMoney("967000.00", availableBalance());
    }


    @Test
    void shouldResetAveragePriceAfterSellingAllShares() {

        marketBuy(10L, "1000.00");

        marketSell(10L, "1100.00");

        BigDecimal averagePrice =
            jdbcTemplate.queryForObject(
                """
                SELECT average_buy_price
                FROM holdings
                WHERE user_id = ?
                  AND stock_id = ?
                """,
                BigDecimal.class,
                userId,
                stockId
            );

        assertMoney("0.0000", averagePrice);

        assertEquals(0L, availableShares());

        assertMoney("1001000.00", availableBalance());
    }


    @Test
    void shouldRejectInsufficientFunds() {

        assertThrows(
            ResponseStatusException.class,
            () -> marketBuy(10000L, "1000.00")
        );

        assertMoney("1000000.00", availableBalance());

        assertEquals(0L, availableShares());

        assertEquals(0L, tradeCount());

        assertEquals(0L, orderCount());
    }


    @Test
    void shouldRejectInsufficientShares() {

        assertThrows(
            ResponseStatusException.class,
            () -> marketSell(10L, "1000.00")
        );

        assertMoney("1000000.00", availableBalance());

        assertEquals(0L, tradeCount());

        assertEquals(0L, orderCount());
    }


    @Test
    void shouldRejectStaleMarketQuote() {

        Instant now = Instant.now();

        PaperExecutionQuote staleQuote =
            new PaperExecutionQuote(
                stockId,
                "NSE",
                symbol,
                new BigDecimal("1000.00"),
                PaperQuoteSource.ANGEL_ONE_REST,
                now.minusSeconds(60),
                now,
                true
            );

        var request = request(
            PaperOrderSide.BUY,
            PaperOrderType.MARKET,
            null,
            10L
        );

        assertThrows(
            ResponseStatusException.class,
            () -> placementService.placeOrder(
                userId,
                stockId,
                request,
                staleQuote
            )
        );

        assertMoney("1000000.00", availableBalance());

        assertEquals(0L, orderCount());

        assertEquals(0L, tradeCount());
    }
}