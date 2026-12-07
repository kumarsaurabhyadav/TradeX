package com.tradex.exchange.portfolio.service;

import com.tradex.exchange.portfolio.model.Holding;
import com.tradex.exchange.portfolio.repository.HoldingRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Locale;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PortfolioSettlementConcurrencyTest {

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private StockRepository stockRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long buyerId;
    private Long sellerId;
    private Long stockId;


    @BeforeEach
    void setUp() {

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        buyerId = createUser("Concurrent Buyer");

        sellerId = createUser("Concurrent Seller");

        stockId = createStock();

        portfolioService.creditShares(
            buyerId,
            stockId,
            20,
            money("3000")
        );

        portfolioService.creditShares(
            sellerId,
            stockId,
            100,
            money("3200")
        );

        portfolioService.reserveShares(
            sellerId,
            stockId,
            30
        );
    }


    // ==============================
    // TEST 1: VALID CONCURRENT TRADES
    // ==============================

    @Test
    void shouldExecuteConcurrentValidSettlements()
        throws Exception {

        List<Boolean> results = executeConcurrently(
            List.of(
                () -> settle(buyerId, sellerId, 10),
                () -> settle(buyerId, sellerId, 20)
            )
        );

        assertEquals(
            2L,
            successCount(results)
        );

        assertHolding(buyerId, 50, 0, "3300");

        assertHolding(sellerId, 70, 0, "3200");

        assertEquals(120L, totalShares());
    }


    // ==============================
    // TEST 2: DOUBLE SPENDING
    // ==============================

    @Test
    void shouldPreventConcurrentShareDoubleSpending()
        throws Exception {

        List<Boolean> results = executeConcurrently(
            List.of(
                () -> settle(buyerId, sellerId, 20),
                () -> settle(buyerId, sellerId, 20)
            )
        );

        assertEquals(
            1L,
            successCount(results)
        );

        assertEquals(
            1L,
            results.stream()
                .filter(result -> !result)
                .count()
        );

        assertHolding(buyerId, 40, 0, "3250");

        assertHolding(sellerId, 70, 10, "3200");

        assertEquals(120L, totalShares());
    }


    // ==============================
    // TEST 3: OPPOSITE DIRECTIONS
    // ==============================

    @Test
    void shouldCompleteOppositeDirectionSettlements()
        throws Exception {

        portfolioService.reserveShares(
            buyerId,
            stockId,
            10
        );

        List<Boolean> results = executeConcurrently(
            List.of(
                () -> settle(buyerId, sellerId, 10),
                () -> settle(sellerId, buyerId, 10)
            )
        );

        assertEquals(
            2L,
            successCount(results)
        );

        Holding buyer = getHolding(buyerId);

        Holding seller = getHolding(sellerId);

        assertEquals(
            20L,
            buyer.getAvailableQuantity()
        );

        assertEquals(
            0L,
            buyer.getLockedQuantity()
        );

        assertEquals(
            80L,
            seller.getAvailableQuantity()
        );

        assertEquals(
            20L,
            seller.getLockedQuantity()
        );

        assertEquals(120L, totalShares());
    }


    // ==============================
    // TEST 4: NEW HOLDING CREATION
    // ==============================

    @Test
    void shouldPreventDuplicateBuyerHoldings()
        throws Exception {

        Long newBuyerId =
            createUser("New Concurrent Buyer");

        assertTrue(
            holdingRepository
                .findByUserIdAndStockId(
                    newBuyerId,
                    stockId
                )
                .isEmpty()
        );

        List<Boolean> results = executeConcurrently(
            List.of(
                () -> settle(newBuyerId, sellerId, 10),
                () -> settle(newBuyerId, sellerId, 20)
            )
        );

        assertEquals(
            2L,
            successCount(results)
        );

        assertHolding(
            newBuyerId,
            30,
            0,
            "3500"
        );

        Long holdingCount =
            jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM holdings
                WHERE user_id = ?
                AND stock_id = ?
                """,
                Long.class,
                newBuyerId,
                stockId
            );

        assertEquals(
            1L,
            holdingCount.longValue()
        );

        assertEquals(120L, totalShares());
    }


    // ==============================
    // TEST 5: LOST UPDATE PREVENTION
    // ==============================

    @Test
    void shouldPreventLostShareUpdates()
        throws Exception {

        List<Callable<Boolean>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            tasks.add(
                () -> settle(
                    buyerId,
                    sellerId,
                    3
                )
            );
        }

        List<Boolean> results =
            executeConcurrently(tasks);

        assertEquals(
            10L,
            successCount(results)
        );

        Holding buyer = getHolding(buyerId);

        assertEquals(
            50L,
            buyer.getAvailableQuantity()
        );

        assertEquals(
            0L,
            buyer.getLockedQuantity()
        );

        // Average price is rounded after each trade.
        // Allow a small accumulated rounding difference.

        BigDecimal difference =
            buyer.getAverageBuyPrice()
                .subtract(money("3300"))
                .abs();

        assertTrue(
            difference.compareTo(
                new BigDecimal("0.0010")
            ) <= 0
        );

        assertHolding(
            sellerId,
            70,
            0,
            "3200"
        );

        assertEquals(120L, totalShares());
    }


    // ==============================
    // TEST 6: MULTIPLE BUYERS
    // ==============================

    @Test
    void shouldPreserveSharesAcrossMultipleBuyers()
        throws Exception {

        List<Long> buyers = new ArrayList<>();

        List<Callable<Boolean>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 5; i++) {

            Long newBuyerId =
                createUser("Buyer " + i);

            buyers.add(newBuyerId);

            tasks.add(
                () -> settle(
                    newBuyerId,
                    sellerId,
                    6
                )
            );
        }

        List<Boolean> results =
            executeConcurrently(tasks);

        assertEquals(
            5L,
            successCount(results)
        );

        for (Long newBuyerId : buyers) {

            assertHolding(
                newBuyerId,
                6,
                0,
                "3500"
            );
        }

        assertHolding(
            sellerId,
            70,
            0,
            "3200"
        );

        assertEquals(120L, totalShares());
    }


    // ==============================
    // CONCURRENT EXECUTION
    // ==============================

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


    private boolean settle(
        Long buyer,
        Long seller,
        long quantity
    ) {

        try {

            portfolioService.settleTrade(
                buyer,
                seller,
                stockId,
                quantity,
                money("3500")
            );

            return true;

        } catch (ResponseStatusException exception) {

            if (
                exception.getStatusCode()
                    .equals(HttpStatus.CONFLICT)
                &&
                "Insufficient locked shares"
                    .equals(exception.getReason())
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


    private Long createUser(String name) {

        User user = new User();

        user.setFullName(name);

        user.setEmail(
            UUID.randomUUID() + "@test.tradex.local"
        );

        user.setPasswordHash(
            "integration-test-only"
        );

        return userRepository
            .saveAndFlush(user)
            .getId();
    }


    private Long createStock() {

        Stock stock = new Stock();

        stock.setSymbol(
            "T" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT)
        );

        stock.setCompanyName(
            "Portfolio Concurrency Test Stock"
        );

        stock.setCurrentPrice(
            money("3500")
        );

        stock.setPreviousClose(
            money("3450")
        );

        stock.setTotalVolume(0L);

        stock.setStatus(StockStatus.ACTIVE);

        return stockRepository
            .saveAndFlush(stock)
            .getId();
    }


    private Holding getHolding(Long userId) {

        return holdingRepository
            .findByUserIdAndStockId(
                userId,
                stockId
            )
            .orElseThrow();
    }


    private void assertHolding(
        Long userId,
        long available,
        long locked,
        String average
    ) {

        Holding holding = getHolding(userId);

        assertEquals(
            available,
            holding.getAvailableQuantity()
        );

        assertEquals(
            locked,
            holding.getLockedQuantity()
        );

        assertEquals(
            0,
            new BigDecimal(average).compareTo(
                holding.getAverageBuyPrice()
            )
        );
    }


    private long totalShares() {

        Long total = jdbcTemplate.queryForObject(
            """
            SELECT COALESCE(
                SUM(available_quantity + locked_quantity),
                0
            )
            FROM holdings
            WHERE stock_id = ?
            """,
            Long.class,
            stockId
        );

        assertNotNull(total);

        return total;
    }


    private BigDecimal money(String value) {

        return new BigDecimal(value).setScale(2);
    }
}