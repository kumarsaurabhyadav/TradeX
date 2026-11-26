package com.tradex.exchange.trade.service;

import com.tradex.exchange.matching.model.MatchResult;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderStatus;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TradeExecutionConcurrencyTest
        extends TradeExecutionTestSupport {


    // TEST 1: CONCURRENT DUPLICATE EXECUTION

    @Test
    void shouldExecuteSameMatchOnlyOnce()
        throws Exception {

        Order buy = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        MatchResult result =
            match(buy, sell, 10, "3500");

        List<Boolean> results =
            executeConcurrently(
                List.of(
                    () -> execute(result),
                    () -> execute(result)
                )
            );

        assertEquals(
            1L,
            successCount(results)
        );

        assertEquals(1L, tradeCount());

        assertWallet(buyerId, "965000", "0");

        assertWallet(sellerId, "1035000", "0");

        assertHolding(buyerId, 10, 0);

        assertHolding(sellerId, 90, 0);

        assertBothWalletsReconciled();
    }


    // TEST 2: PREVENT BUY ORDER OVERFILL

    @Test
    void shouldPreventConcurrentBuyOrderOverfill()
        throws Exception {

        Order buy = createBuyOrder(10, "3500");

        Order sell1 = createSellOrder(10, "3500");

        Order sell2 = createSellOrder(10, "3500");

        List<Boolean> results =
            executeConcurrently(
                List.of(
                    () -> execute(
                        match(buy, sell1, 10, "3500")
                    ),
                    () -> execute(
                        match(buy, sell2, 10, "3500")
                    )
                )
            );

        assertEquals(
            1L,
            successCount(results)
        );

        assertEquals(1L, tradeCount());

        assertOrder(
            buy.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        long totalSellFilled =
            getOrder(sell1.getId()).getFilledQuantity()
            +
            getOrder(sell2.getId()).getFilledQuantity();

        assertEquals(10L, totalSellFilled);

        assertWallet(buyerId, "965000", "0");

        assertHolding(buyerId, 10, 0);

        assertHolding(sellerId, 80, 10);

        assertBothWalletsReconciled();
    }


    // TEST 3: PREVENT SELL ORDER OVERFILL

    @Test
    void shouldPreventConcurrentSellOrderOverfill()
        throws Exception {

        Order buy1 = createBuyOrder(10, "3500");

        Order buy2 = createBuyOrder(10, "3500");

        Order sell = createSellOrder(10, "3500");

        List<Boolean> results =
            executeConcurrently(
                List.of(
                    () -> execute(
                        match(buy1, sell, 10, "3500")
                    ),
                    () -> execute(
                        match(buy2, sell, 10, "3500")
                    )
                )
            );

        assertEquals(
            1L,
            successCount(results)
        );

        assertEquals(1L, tradeCount());

        assertOrder(
            sell.getId(),
            10,
            0,
            OrderStatus.FILLED
        );

        assertWallet(buyerId, "930000", "35000");

        assertWallet(sellerId, "1035000", "0");

        assertHolding(buyerId, 10, 0);

        assertHolding(sellerId, 90, 0);

        assertBothWalletsReconciled();
    }


    // TEST 4: VALID CONCURRENT PARTIAL FILLS

    @Test
    void shouldExecuteValidConcurrentPartialFills()
        throws Exception {

        Order buy = createBuyOrder(20, "3500");

        Order sell1 = createSellOrder(10, "3500");

        Order sell2 = createSellOrder(10, "3500");

        List<Boolean> results =
            executeConcurrently(
                List.of(
                    () -> execute(
                        match(buy, sell1, 10, "3500")
                    ),
                    () -> execute(
                        match(buy, sell2, 10, "3500")
                    )
                )
            );

        assertEquals(
            2L,
            successCount(results)
        );

        assertEquals(2L, tradeCount());

        assertOrder(
            buy.getId(),
            20,
            0,
            OrderStatus.FILLED
        );

        assertWallet(buyerId, "930000", "0");

        assertWallet(sellerId, "1070000", "0");

        assertHolding(buyerId, 20, 0);

        assertHolding(sellerId, 80, 0);

        assertEquals(
            20L,
            getStock().getTotalVolume()
        );

        assertBothWalletsReconciled();
    }


    // TEST 5: PREVENT LOST VOLUME UPDATES

    @Test
    void shouldPreserveStockVolumeAcrossConcurrentTrades()
        throws Exception {

        List<Callable<Boolean>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            Order buy = createBuyOrder(2, "3500");

            Order sell = createSellOrder(2, "3500");

            MatchResult result =
                match(buy, sell, 2, "3500");

            tasks.add(
                () -> execute(result)
            );
        }

        List<Boolean> results =
            executeConcurrently(tasks);

        assertEquals(
            10L,
            successCount(results)
        );

        assertEquals(10L, tradeCount());

        assertEquals(
            20L,
            getStock().getTotalVolume()
        );

        assertHolding(buyerId, 20, 0);

        assertHolding(sellerId, 80, 0);

        assertWallet(buyerId, "930000", "0");

        assertWallet(sellerId, "1070000", "0");

        assertBothWalletsReconciled();
    }


    // TEST 6: CONCURRENT PRICE IMPROVEMENT

    @Test
    void shouldPreserveFundsDuringConcurrentRefunds()
        throws Exception {

        Order buy = createBuyOrder(20, "3500");

        Order sell1 = createSellOrder(10, "3480");

        Order sell2 = createSellOrder(10, "3490");

        List<Boolean> results =
            executeConcurrently(
                List.of(
                    () -> execute(
                        match(buy, sell1, 10, "3480")
                    ),
                    () -> execute(
                        match(buy, sell2, 10, "3490")
                    )
                )
            );

        assertEquals(
            2L,
            successCount(results)
        );

        assertEquals(2L, tradeCount());

        assertWallet(buyerId, "930300", "0");

        assertWallet(sellerId, "1069700", "0");

        assertHolding(buyerId, 20, 0);

        assertHolding(sellerId, 80, 0);

        assertMoney(
            "3485",
            getHolding(buyerId).getAverageBuyPrice()
        );

        assertEquals(
            20L,
            getStock().getTotalVolume()
        );

        assertBothWalletsReconciled();
    }


    // EXECUTE MATCH

    private boolean execute(MatchResult result) {

        try {

            tradeExecutionService.executeTrade(
                result
            );

            return true;

        } catch (ResponseStatusException exception) {

            if (
                exception.getStatusCode()
                    .equals(HttpStatus.CONFLICT)
                &&
                (
                    "Order is not executable"
                        .equals(exception.getReason())
                    ||
                    "Trade already executed for this order pair"
                        .equals(exception.getReason())
                )
            ) {

                return false;
            }

            throw exception;
        }
    }


    private long successCount(
        List<Boolean> results
    ) {

        return results.stream()
            .filter(Boolean::booleanValue)
            .count();
    }


    // CONCURRENT EXECUTION HELPER

    private List<Boolean> executeConcurrently(
        List<Callable<Boolean>> tasks
    ) throws Exception {

        ExecutorService executor =
            Executors.newFixedThreadPool(
                tasks.size()
            );

        CountDownLatch readyLatch =
            new CountDownLatch(tasks.size());

        CountDownLatch startLatch =
            new CountDownLatch(1);

        List<Future<Boolean>> futures =
            new ArrayList<>();

        try {

            for (Callable<Boolean> task : tasks) {

                futures.add(
                    executor.submit(() -> {

                        readyLatch.countDown();

                        if (!startLatch.await(
                            10,
                            TimeUnit.SECONDS
                        )) {

                            throw new IllegalStateException(
                                "Worker start timeout"
                            );
                        }

                        return task.call();
                    })
                );
            }

            assertTrue(
                readyLatch.await(
                    10,
                    TimeUnit.SECONDS
                )
            );

            startLatch.countDown();

            List<Boolean> results =
                new ArrayList<>();

            for (Future<Boolean> future : futures) {

                results.add(
                    future.get(
                        30,
                        TimeUnit.SECONDS
                    )
                );
            }

            return results;

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    10,
                    TimeUnit.SECONDS
                )
            );
        }
    }
}