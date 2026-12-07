package com.tradex.exchange.matching.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tradex.exchange.matching.model.MatchResult;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.orderbook.model.BookOrder;

import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineTest {

    private MatchingEngine matchingEngine;

    @BeforeEach
    void setUp() {

        matchingEngine = new MatchingEngine();
    }

    // Helper method to create test orders

    private BookOrder createOrder(
            Long orderId,
            Long userId,
            Long stockId,
            OrderSide side,
            String price,
            long quantity
    ) {

        return new BookOrder(
                orderId,
                userId,
                stockId,
                side,
                new BigDecimal(price),
                quantity,
                Instant.now()
        );
    }


    // Test 1: Exact price and quantity match

    @Test
    void shouldMatchEqualPriceAndQuantity() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 10
        );

        Optional<MatchResult> result =
                matchingEngine.match(buy, sell);

        assertTrue(result.isPresent());

        MatchResult match = result.orElseThrow();

        assertEquals(10L, match.executionQuantity());

        assertEquals(
                new BigDecimal("3500.0000"),
                match.executionPrice()
        );

        assertEquals(
                new BigDecimal("35000.0000"),
                match.tradeValue()
        );

        assertEquals(1L, match.buyOrderId());

        assertEquals(2L, match.sellOrderId());
    }


    // Test 2: Partial BUY execution

    @Test
    void shouldPartiallyFillBuyOrder() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 50
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 30
        );

        MatchResult result =
                matchingEngine.match(buy, sell)
                        .orElseThrow();

        assertEquals(30L, result.executionQuantity());

        assertEquals(
                20L,
                buy.remainingQuantity()
                        - result.executionQuantity()
        );
    }


    // Test 3: Partial SELL execution

    @Test
    void shouldPartiallyFillSellOrder() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 30
        );

        MatchResult result =
                matchingEngine.match(buy, sell)
                        .orElseThrow();

        assertEquals(10L, result.executionQuantity());

        assertEquals(
                20L,
                sell.remainingQuantity()
                        - result.executionQuantity()
        );
    }


    // Test 4: Incompatible prices

    @Test
    void shouldNotMatchIncompatiblePrices() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3490.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(buy, sell).isEmpty()
        );
    }


    // Test 5: Incoming BUY gets resting SELL price

    @Test
    void shouldExecuteAtRestingSellPrice() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3490.0000", 10
        );

        MatchResult result =
                matchingEngine.match(buy, sell)
                        .orElseThrow();

        assertEquals(
                new BigDecimal("3490.0000"),
                result.executionPrice()
        );

        assertEquals(
                new BigDecimal("34900.0000"),
                result.tradeValue()
        );
    }


    // Test 6: Incoming SELL gets resting BUY price

    @Test
    void shouldExecuteAtRestingBuyPrice() {

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3490.0000", 10
        );

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        MatchResult result =
                matchingEngine.match(sell, buy)
                        .orElseThrow();

        assertEquals(
                new BigDecimal("3500.0000"),
                result.executionPrice()
        );

        assertEquals(1L, result.buyOrderId());

        assertEquals(2L, result.sellOrderId());
    }


    // Test 7: Prevent self-trading

    @Test
    void shouldPreventSelfTrading() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 10L, 1L,
                OrderSide.SELL, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(buy, sell).isEmpty()
        );
    }


    // Test 8: Different stocks

    @Test
    void shouldNotMatchDifferentStocks() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                2L, 20L, 2L,
                OrderSide.SELL, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(buy, sell).isEmpty()
        );
    }


    // Test 9: Same order sides

    @Test
    void shouldNotMatchSameOrderSides() {

        BookOrder first = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder second = createOrder(
                2L, 20L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(first, second).isEmpty()
        );
    }


    // Test 10: Zero remaining quantity

    @Test
    void shouldNotMatchZeroQuantity() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 0
        );

        BookOrder sell = createOrder(
                2L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(buy, sell).isEmpty()
        );
    }


    // Test 11: Same order ID

    @Test
    void shouldNotMatchSameOrderId() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        BookOrder sell = createOrder(
                1L, 20L, 1L,
                OrderSide.SELL, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(buy, sell).isEmpty()
        );
    }


    // Test 12: Null orders

    @Test
    void shouldNotMatchNullOrders() {

        BookOrder buy = createOrder(
                1L, 10L, 1L,
                OrderSide.BUY, "3500.0000", 10
        );

        assertTrue(
                matchingEngine.match(null, buy).isEmpty()
        );

        assertTrue(
                matchingEngine.match(buy, null).isEmpty()
        );

        assertTrue(
                matchingEngine.match(null, null).isEmpty()
        );
    }
}