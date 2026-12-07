package com.tradex.exchange.wallet.service;

import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.service.LedgerService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.dto.WalletResponse;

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

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class WalletSettlementConcurrencyTest {

    @Autowired
    private WalletService walletService;

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long buyerId;
    private Long sellerId;

    private Long buyerWalletId;
    private Long sellerWalletId;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        String database = jdbcTemplate.queryForObject(
            "SELECT current_database()",
            String.class
        );

        assertEquals(
            "tradex_test_db",
            database,
            "Concurrency tests must use the test database"
        );

        buyerId = createUser("Concurrent Buyer");

        sellerId = createUser("Concurrent Seller");

        buyerWalletId = walletService
            .createWallet(buyerId)
            .walletId();

        sellerWalletId = walletService
            .createWallet(sellerId)
            .walletId();

        reserveFunds(
            buyerId,
            buyerWalletId,
            "35000"
        );
    }


    // ==============================
    // TEST 1: CONCURRENT VALID TRADES
    // ==============================

    @Test
    void shouldExecuteConcurrentValidSettlements()
        throws Exception {

        List<SettlementOutcome> results =
            executeConcurrently(
                List.of(
                    () -> settle(
                        buyerId,
                        sellerId,
                        4,
                        newReference()
                    ),
                    () -> settle(
                        buyerId,
                        sellerId,
                        6,
                        newReference()
                    )
                )
            );

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            2
        );

        assertWallet(
            buyerId,
            "965000",
            "0"
        );

        assertWallet(
            sellerId,
            "1035000",
            "0"
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // TEST 2: DOUBLE SPENDING
    // ==============================

    @Test
    void shouldPreventConcurrentDoubleSpending()
        throws Exception {

        List<SettlementOutcome> results =
            executeConcurrently(
                List.of(
                    () -> settle(
                        buyerId,
                        sellerId,
                        6,
                        newReference()
                    ),
                    () -> settle(
                        buyerId,
                        sellerId,
                        6,
                        newReference()
                    )
                )
            );

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            1
        );

        assertOutcomeCount(
            results,
            SettlementOutcome.INSUFFICIENT_FUNDS,
            1
        );

        assertWallet(
            buyerId,
            "965000",
            "14000"
        );

        assertWallet(
            sellerId,
            "1021000",
            "0"
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // TEST 3: DUPLICATE SETTLEMENT
    // ==============================

    @Test
    void shouldPreventConcurrentDuplicateSettlement()
        throws Exception {

        String reference = newReference();

        List<SettlementOutcome> results =
            executeConcurrently(
                List.of(
                    () -> settle(
                        buyerId,
                        sellerId,
                        4,
                        reference
                    ),
                    () -> settle(
                        buyerId,
                        sellerId,
                        4,
                        reference
                    )
                )
            );

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            1
        );

        assertOutcomeCount(
            results,
            SettlementOutcome.DUPLICATE,
            1
        );

        assertWallet(
            buyerId,
            "965000",
            "21000"
        );

        assertWallet(
            sellerId,
            "1014000",
            "0"
        );

        assertEquals(
            1,
            transactionCount(
                "TRADE_SETTLEMENT:" + reference
            )
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // TEST 4: OPPOSITE DIRECTION
    // ==============================

    @Test
    void shouldCompleteOppositeDirectionSettlements()
        throws Exception {

        reserveFunds(
            sellerId,
            sellerWalletId,
            "35000"
        );

        List<SettlementOutcome> results =
            executeConcurrently(
                List.of(
                    () -> settle(
                        buyerId,
                        sellerId,
                        10,
                        newReference()
                    ),
                    () -> settle(
                        sellerId,
                        buyerId,
                        10,
                        newReference()
                    )
                )
            );

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            2
        );

        assertWallet(
            buyerId,
            "1000000",
            "0"
        );

        assertWallet(
            sellerId,
            "1000000",
            "0"
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // TEST 5: LOST UPDATE PREVENTION
    // ==============================

    @Test
    void shouldPreventLostUpdates()
        throws Exception {

        List<Callable<SettlementOutcome>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            tasks.add(
                () -> settle(
                    buyerId,
                    sellerId,
                    1,
                    newReference()
                )
            );
        }

        List<SettlementOutcome> results =
            executeConcurrently(tasks);

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            10
        );

        assertWallet(
            buyerId,
            "965000",
            "0"
        );

        assertWallet(
            sellerId,
            "1035000",
            "0"
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // TEST 6: MONEY CONSERVATION
    // ==============================

    @Test
    void shouldPreserveMoneyDuringConcurrentSettlement()
        throws Exception {

        BigDecimal totalBefore =
            totalFunds(buyerId)
                .add(totalFunds(sellerId));

        List<Callable<SettlementOutcome>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 5; i++) {

            tasks.add(() -> {

                walletService.settleTrade(
                    buyerId,
                    sellerId,
                    money("3500"),
                    money("3480"),
                    2,
                    newReference()
                );

                return SettlementOutcome.SUCCESS;
            });
        }

        List<SettlementOutcome> results =
            executeConcurrently(tasks);

        assertOutcomeCount(
            results,
            SettlementOutcome.SUCCESS,
            5
        );

        BigDecimal totalAfter =
            totalFunds(buyerId)
                .add(totalFunds(sellerId));

        assertEquals(
            0,
            totalBefore.compareTo(totalAfter)
        );

        assertMoney(
            "2000000",
            totalAfter
        );

        assertWallet(
            buyerId,
            "965200",
            "0"
        );

        assertWallet(
            sellerId,
            "1034800",
            "0"
        );

        assertBothWalletsReconciled();
    }


    // ==============================
    // CONCURRENT EXECUTION ENGINE
    // ==============================

    private List<SettlementOutcome> executeConcurrently(
        List<Callable<SettlementOutcome>> tasks
    ) throws Exception {

        int threadCount = tasks.size();

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        CountDownLatch readyLatch =
            new CountDownLatch(threadCount);

        CountDownLatch startLatch =
            new CountDownLatch(1);

        List<Future<SettlementOutcome>> futures =
            new ArrayList<>();

        try {

            for (Callable<SettlementOutcome> task : tasks) {

                Future<SettlementOutcome> future =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        if (!startLatch.await(
                            10,
                            TimeUnit.SECONDS
                        )) {

                            throw new IllegalStateException(
                                "Thread start timeout"
                            );
                        }

                        return task.call();
                    });

                futures.add(future);
            }

            assertTrue(
                readyLatch.await(
                    10,
                    TimeUnit.SECONDS
                ),
                "Worker threads failed to become ready"
            );

            // Release all waiting worker threads.

            startLatch.countDown();

            List<SettlementOutcome> results =
                new ArrayList<>();

            for (Future<SettlementOutcome> future : futures) {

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
                ),
                "Worker threads failed to terminate"
            );
        }
    }


    // ==============================
    // SETTLEMENT HELPER
    // ==============================

    private SettlementOutcome settle(
        Long buyer,
        Long seller,
        long quantity,
        String reference
    ) {

        try {

            walletService.settleTrade(
                buyer,
                seller,
                money("3500"),
                money("3500"),
                quantity,
                reference
            );

            return SettlementOutcome.SUCCESS;

        } catch (ResponseStatusException exception) {

            if (
                exception.getStatusCode()
                    .equals(HttpStatus.CONFLICT)
                &&
                "Insufficient locked funds for settlement"
                    .equals(exception.getReason())
            ) {

                return SettlementOutcome.INSUFFICIENT_FUNDS;
            }

            throw exception;

        } catch (IllegalStateException exception) {

            if (
                exception.getMessage() != null
                &&
                exception.getMessage().startsWith(
                    "Duplicate ledger transaction:"
                )
            ) {

                return SettlementOutcome.DUPLICATE;
            }

            throw exception;
        }
    }


    // ==============================
    // SETTLEMENT OUTCOME
    // ==============================

    private enum SettlementOutcome {

        SUCCESS,

        INSUFFICIENT_FUNDS,

        DUPLICATE
    }


    // ==============================
    // ASSERT OUTCOME COUNT
    // ==============================

    private void assertOutcomeCount(
        List<SettlementOutcome> results,
        SettlementOutcome expected,
        long expectedCount
    ) {

        long actualCount = results.stream()
            .filter(result -> result == expected)
            .count();

        assertEquals(
            expectedCount,
            actualCount,
            "Unexpected settlement outcome: " + expected
        );
    }


    // ==============================
    // CREATE TEST USER
    // ==============================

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


    // ==============================
    // RESERVE WALLET FUNDS
    // ==============================

    private void reserveFunds(
        Long userId,
        Long walletId,
        String amount
    ) {

        BigDecimal value = money(amount);

        walletService.reserveFunds(
            userId,
            value
        );

        ledgerService.recordFundReservation(
            walletId,
            value,
            "TEST_RESERVATION:" + newReference()
        );
    }


    // ==============================
    // VERIFY WALLET
    // ==============================

    private void assertWallet(
        Long userId,
        String available,
        String locked
    ) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        assertMoney(
            available,
            wallet.availableBalance()
        );

        assertMoney(
            locked,
            wallet.lockedBalance()
        );
    }


    // ==============================
    // LEDGER RECONCILIATION
    // ==============================

    private void assertBothWalletsReconciled() {

        assertLedgerMatchesWallet(
            buyerId,
            buyerWalletId
        );

        assertLedgerMatchesWallet(
            sellerId,
            sellerWalletId
        );
    }


    private void assertLedgerMatchesWallet(
        Long userId,
        Long walletId
    ) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        BigDecimal ledgerAvailable =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.AVAILABLE_FUNDS
            );

        BigDecimal ledgerLocked =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.LOCKED_FUNDS
            );

        assertEquals(
            0,
            wallet.availableBalance()
                .compareTo(ledgerAvailable)
        );

        assertEquals(
            0,
            wallet.lockedBalance()
                .compareTo(ledgerLocked)
        );
    }


    // ==============================
    // COUNT LEDGER TRANSACTIONS
    // ==============================

    private int transactionCount(String reference) {

        Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM ledger_transactions
            WHERE reference_id = ?
            """,
            Integer.class,
            reference
        );

        return count == null ? 0 : count;
    }


    private BigDecimal totalFunds(Long userId) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        return wallet.availableBalance()
            .add(wallet.lockedBalance());
    }


    private String newReference() {

        return UUID.randomUUID().toString();
    }


    private BigDecimal money(String value) {

        return new BigDecimal(value).setScale(2);
    }


    private void assertMoney(
        String expected,
        BigDecimal actual
    ) {

        assertNotNull(actual);

        assertEquals(
            0,
            money(expected).compareTo(actual),
            "Expected: " + expected +
            ", Actual: " + actual
        );
    }
}