package com.tradex.exchange.papertrading.service;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderType;

class PaperTradingConcurrencyIntegrationTest
    extends PaperTradingTestSupport {


    @Test
    void shouldPreventDuplicateMarketOrders()
        throws Exception {

        var request = request(
            PaperOrderSide.BUY,
            PaperOrderType.MARKET,
            null,
            10L
        );

        Callable<Long> operation = () ->
            placementService.placeOrder(
                userId,
                stockId,
                request,
                quote("1000.00")
            ).getId();

        var result = runConcurrently(
            operation,
            operation
        );

        assertEquals(
            result.first(),
            result.second()
        );

        assertEquals(1L, orderCount());

        assertEquals(1L, tradeCount());

        assertEquals(10L, availableShares());

        assertMoney("990000.00", availableBalance());
    }


    @Test
    void shouldPreventDuplicateLimitReservations()
        throws Exception {

        var request = request(
            PaperOrderSide.BUY,
            PaperOrderType.LIMIT,
            "1100.00",
            10L
        );

        Callable<Long> operation = () ->
            placementService.placeOrder(
                userId,
                stockId,
                request,
                null
            ).getId();

        var result = runConcurrently(
            operation,
            operation
        );

        assertEquals(
            result.first(),
            result.second()
        );

        assertEquals(1L, orderCount());

        assertMoney("989000.00", availableBalance());

        assertMoney("11000.00", lockedBalance());
    }


    @Test
    void shouldPreventDoubleExecution()
        throws Exception {

        PaperOrder order = limitBuy(10L, "1100.00");

        Callable<Long> operation = () ->
            executionService.executeOrder(
                order.getId(),
                quote("1000.00")
            ).getId();

        var result = runConcurrently(
            operation,
            operation
        );

        assertEquals(
            result.first(),
            result.second()
        );

        assertEquals(
            "FILLED",
            orderStatus(order.getId())
        );

        assertEquals(1L, tradeCount());

        assertEquals(10L, availableShares());

        assertMoney("990000.00", availableBalance());

        assertMoney("0.00", lockedBalance());
    }


    @Test
    void shouldHandleExecutionAndCancellationRace()
        throws Exception {

        PaperOrder order = limitBuy(10L, "1100.00");

        Callable<Boolean> execute = () -> {

            try {

                executionService.executeOrder(
                    order.getId(),
                    quote("1000.00")
                );

                return true;

            } catch (ResponseStatusException exception) {

                assertEquals(
                    409,
                    exception.getStatusCode().value()
                );

                return false;
            }
        };

        Callable<Boolean> cancel = () -> {

            try {

                cancellationService.cancelOrder(
                    userId,
                    order.getId()
                );

                return true;

            } catch (ResponseStatusException exception) {

                assertEquals(
                    409,
                    exception.getStatusCode().value()
                );

                return false;
            }
        };

        var result = runConcurrently(
            execute,
            cancel
        );

        assertNotEquals(
            result.first(),
            result.second()
        );

        String status = orderStatus(order.getId());

        assertMoney("0.00", lockedBalance());

        if ("FILLED".equals(status)) {

            assertTrue(result.first());

            assertFalse(result.second());

            assertEquals(1L, tradeCount());

            assertEquals(10L, availableShares());

            assertMoney(
                "990000.00",
                availableBalance()
            );

        } else {

            assertEquals("CANCELLED", status);

            assertFalse(result.first());

            assertTrue(result.second());

            assertEquals(0L, tradeCount());

            assertEquals(0L, availableShares());

            assertMoney(
                "1000000.00",
                availableBalance()
            );
        }
    }


    @Test
    void shouldPreventConcurrentOverspending()
        throws Exception {

        Callable<Boolean> operation = () -> {

            try {

                marketBuy(600L, "1000.00");

                return true;

            } catch (ResponseStatusException exception) {

                assertEquals(
                    409,
                    exception.getStatusCode().value()
                );

                return false;
            }
        };

        var result = runConcurrently(
            operation,
            operation
        );

        assertNotEquals(
            result.first(),
            result.second()
        );

        assertEquals(1L, orderCount());

        assertEquals(1L, tradeCount());

        assertEquals(600L, availableShares());

        assertMoney("400000.00", availableBalance());
    }


    private <T> ConcurrentResult<T> runConcurrently(
        Callable<T> first,
        Callable<T> second
    ) throws Exception {

        var executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch ready =
            new CountDownLatch(2);

        CountDownLatch start =
            new CountDownLatch(1);

        try {

            var firstFuture = executor.submit(() -> {

                ready.countDown();

                if (!start.await(5, TimeUnit.SECONDS)) {

                    throw new IllegalStateException(
                        "Start signal timed out"
                    );
                }

                return first.call();
            });

            var secondFuture = executor.submit(() -> {

                ready.countDown();

                if (!start.await(5, TimeUnit.SECONDS)) {

                    throw new IllegalStateException(
                        "Start signal timed out"
                    );
                }

                return second.call();
            });

            assertTrue(
                ready.await(5, TimeUnit.SECONDS)
            );

            start.countDown();

            return new ConcurrentResult<>(
                firstFuture.get(20, TimeUnit.SECONDS),
                secondFuture.get(20, TimeUnit.SECONDS)
            );

        } finally {

            start.countDown();

            executor.shutdownNow();

            executor.awaitTermination(
                5,
                TimeUnit.SECONDS
            );
        }
    }


    private record ConcurrentResult<T>(
        T first,
        T second
    ) {}
}