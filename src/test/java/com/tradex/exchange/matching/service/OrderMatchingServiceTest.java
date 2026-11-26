package com.tradex.exchange.matching.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.tradex.exchange.matching.model.MatchingResult;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.orderbook.model.BookOrder;

import static org.junit.jupiter.api.Assertions.*;

class OrderMatchingServiceTest {

    private OrderMatchingService matchingService;

    private static final Instant BASE_TIME =
        Instant.parse("2026-01-01T10:00:00Z");


    @BeforeEach
    void setUp() {

        matchingService = new OrderMatchingService(
            new MatchingEngine()
        );
    }


    private BookOrder order(

        long orderId,

        long userId,

        OrderSide side,

        String price,

        long quantity,

        long seconds

    ) {

        return new BookOrder(

            orderId,

            userId,

            1L,

            side,

            new BigDecimal(price),

            quantity,

            BASE_TIME.plusSeconds(seconds)
        );
    }


    // Test 1: Match multiple SELL orders

    @Test
    void shouldMatchMultipleSellOrders() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500.0000", 100, 10
        );

        List<BookOrder> sells = List.of(

            order(101, 20, OrderSide.SELL,
                "3480.0000", 20, 1),

            order(102, 21, OrderSide.SELL,
                "3490.0000", 30, 2),

            order(103, 22, OrderSide.SELL,
                "3490.0000", 40, 3),

            order(104, 23, OrderSide.SELL,
                "3500.0000", 25, 4),

            order(105, 24, OrderSide.SELL,
                "3510.0000", 50, 5)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertEquals(4, result.totalTrades());

        assertEquals(100L, result.executedQuantity());

        assertEquals(0L, result.remainingQuantity());

        assertTrue(result.isFullyMatched());

        assertEquals(
            new BigDecimal("348900.0000"),
            result.totalTradeValue()
        );

        assertEquals(
            10L,
            result.matches().get(3).executionQuantity()
        );
    }


    // Test 2: Lowest SELL price first

    @Test
    void shouldPrioritizeLowestSellPrice() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        List<BookOrder> sells = List.of(

            order(101, 20, OrderSide.SELL,
                "3500", 10, 1),

            order(102, 21, OrderSide.SELL,
                "3490", 10, 2)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertEquals(1, result.totalTrades());

        assertEquals(
            102L,
            result.matches().getFirst().sellOrderId()
        );
    }


    // Test 3: Highest BUY price first

    @Test
    void shouldPrioritizeHighestBuyPrice() {

        BookOrder sell = order(
            1, 10, OrderSide.SELL,
            "3490", 10, 10
        );

        List<BookOrder> buys = List.of(

            order(101, 20, OrderSide.BUY,
                "3490", 10, 1),

            order(102, 21, OrderSide.BUY,
                "3500", 10, 2)
        );

        MatchingResult result =
            matchingService.matchOrder(sell, buys);

        assertEquals(
            102L,
            result.matches().getFirst().buyOrderId()
        );

        assertEquals(
            new BigDecimal("3500"),
            result.matches().getFirst().executionPrice()
        );
    }


    // Test 4: FIFO for equal prices

    @Test
    void shouldFollowTimePriority() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        List<BookOrder> sells = List.of(

            order(102, 20, OrderSide.SELL,
                "3500", 10, 5),

            order(101, 21, OrderSide.SELL,
                "3500", 10, 1)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertEquals(
            101L,
            result.matches().getFirst().sellOrderId()
        );
    }


    // Test 5: Same timestamp -> smaller ID first

    @Test
    void shouldUseOrderIdAsTieBreaker() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        List<BookOrder> sells = List.of(

            order(102, 20, OrderSide.SELL,
                "3500", 10, 1),

            order(101, 21, OrderSide.SELL,
                "3500", 10, 1)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertEquals(
            101L,
            result.matches().getFirst().sellOrderId()
        );
    }


    // Test 6: Partial matching

    @Test
    void shouldPartiallyMatchIncomingOrder() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 100, 10
        );

        List<BookOrder> sells = List.of(

            order(101, 20, OrderSide.SELL,
                "3500", 30, 1),

            order(102, 21, OrderSide.SELL,
                "3500", 20, 2)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertEquals(50L, result.executedQuantity());

        assertEquals(50L, result.remainingQuantity());

        assertTrue(result.isPartiallyMatched());

        assertFalse(result.isFullyMatched());
    }


    // Test 7: Incompatible prices

    @Test
    void shouldNotMatchIncompatiblePrices() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3490", 10, 10
        );

        List<BookOrder> sells = List.of(

            order(101, 20, OrderSide.SELL,
                "3500", 10, 1)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertFalse(result.hasMatches());

        assertEquals(0L, result.executedQuantity());

        assertEquals(10L, result.remainingQuantity());
    }


    // Test 8: Empty order book

    @Test
    void shouldHandleEmptyOrderBook() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        MatchingResult result =
            matchingService.matchOrder(
                buy,
                List.of()
            );

        assertEquals(0, result.totalTrades());

        assertEquals(10L, result.remainingQuantity());
    }


    // Test 9: Self-trade prevention

    @Test
    void shouldStopAtSelfOwnedRestingOrder() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        List<BookOrder> sells = List.of(

            order(101, 10, OrderSide.SELL,
                "3490", 10, 1),

            order(102, 20, OrderSide.SELL,
                "3500", 10, 2)
        );

        MatchingResult result =
            matchingService.matchOrder(buy, sells);

        assertFalse(result.hasMatches());

        assertEquals(10L, result.remainingQuantity());
    }


    // Test 10: Duplicate resting orders

    @Test
    void shouldNotProcessDuplicateOrders() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 100, 10
        );

        BookOrder sell = order(
            101, 20, OrderSide.SELL,
            "3500", 30, 1
        );

        MatchingResult result =
            matchingService.matchOrder(
                buy,
                List.of(sell, sell)
            );

        assertEquals(1, result.totalTrades());

        assertEquals(30L, result.executedQuantity());

        assertEquals(70L, result.remainingQuantity());
    }


    // Test 11: Different stocks

    @Test
    void shouldIgnoreDifferentStocks() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 10, 10
        );

        BookOrder sell = new BookOrder(

            101L,
            20L,
            2L,
            OrderSide.SELL,
            new BigDecimal("3500"),
            10,
            BASE_TIME
        );

        MatchingResult result =
            matchingService.matchOrder(
                buy,
                List.of(sell)
            );

        assertFalse(result.hasMatches());
    }


    // Test 12: Invalid incoming quantity

    @Test
    void shouldRejectInvalidQuantity() {

        BookOrder buy = order(
            1, 10, OrderSide.BUY,
            "3500", 0, 10
        );

        assertThrows(

            IllegalArgumentException.class,

            () -> matchingService.matchOrder(
                buy,
                List.of()
            )
        );
    }
}