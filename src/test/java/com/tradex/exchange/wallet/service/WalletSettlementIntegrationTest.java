package com.tradex.exchange.wallet.service;

import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.service.LedgerService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.dto.WalletSettlementResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class WalletSettlementIntegrationTest {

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

    private String referenceId;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        // Safety check: never run on development DB

        String database = jdbcTemplate.queryForObject(
            "SELECT current_database()",
            String.class
        );

        assertEquals(
            "tradex_test_db",
            database,
            "Integration tests must use the test database"
        );

        referenceId = UUID.randomUUID().toString();

        buyerId = createUser("Buyer");

        sellerId = createUser("Seller");

        buyerWalletId = walletService
            .createWallet(buyerId)
            .walletId();

        sellerWalletId = walletService
            .createWallet(sellerId)
            .walletId();

        reserveBuyerFunds("35000");
    }


    // ==============================
    // TEST 1: FULL SETTLEMENT
    // ==============================

    @Test
    void shouldPersistFullSettlement() {

        WalletSettlementResponse result =
            walletService.settleTrade(
                buyerId,
                sellerId,
                money("3500"),
                money("3500"),
                10,
                referenceId
            );

        assertMoney("35000", result.tradeValue());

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
    }


    // ==============================
    // TEST 2: PARTIAL SETTLEMENT
    // ==============================

    @Test
    void shouldPreserveRemainingLockedFunds() {

        walletService.settleTrade(
            buyerId,
            sellerId,
            money("3500"),
            money("3500"),
            4,
            referenceId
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
    }


    // ==============================
    // TEST 3: PRICE IMPROVEMENT
    // ==============================

    @Test
    void shouldPersistPriceImprovementRefund() {

        WalletSettlementResponse result =
            walletService.settleTrade(
                buyerId,
                sellerId,
                money("3500"),
                money("3480"),
                10,
                referenceId
            );

        assertMoney("200", result.refundAmount());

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

        assertEquals(
            1,
            transactionCount(
                "TRADE_REFUND:" + referenceId
            )
        );
    }


    // ==============================
    // TEST 4: LEDGER RECONCILIATION
    // ==============================

    @Test
    void shouldReconcileWalletAndLedger() {

        walletService.settleTrade(
            buyerId,
            sellerId,
            money("3500"),
            money("3480"),
            10,
            referenceId
        );

        assertLedgerMatchesWallet(
            buyerId,
            buyerWalletId
        );

        assertLedgerMatchesWallet(
            sellerId,
            sellerWalletId
        );
    }


    // ==============================
    // TEST 5: DUPLICATE SETTLEMENT
    // ==============================

    @Test
    void shouldPreventDuplicateSettlement() {

        walletService.settleTrade(
            buyerId,
            sellerId,
            money("3500"),
            money("3480"),
            4,
            referenceId
        );

        // Enough locked funds remain for another
        // execution, so duplicate reference protection
        // must reject the second settlement.

        assertThrows(
            IllegalStateException.class,
            () -> walletService.settleTrade(
                buyerId,
                sellerId,
                money("3500"),
                money("3480"),
                4,
                referenceId
            )
        );

        assertWallet(
            buyerId,
            "965080",
            "21000"
        );

        assertWallet(
            sellerId,
            "1013920",
            "0"
        );

        assertEquals(
            1,
            transactionCount(
                "TRADE_SETTLEMENT:" + referenceId
            )
        );

        assertEquals(
            1,
            transactionCount(
                "TRADE_REFUND:" + referenceId
            )
        );

        assertLedgerMatchesWallet(
            buyerId,
            buyerWalletId
        );

        assertLedgerMatchesWallet(
            sellerId,
            sellerWalletId
        );
    }


    // ==============================
    // TEST 6: TRANSACTION ROLLBACK
    // ==============================

    @Test
    void shouldRollbackWhenRefundLedgerFails() {

        // Pre-create the refund reference to force
        // a duplicate ledger reference failure.

        ledgerService.recordFundRelease(
            buyerWalletId,
            money("200"),
            "TRADE_REFUND:" + referenceId
        );

        // Keep the wallet consistent with this
        // deliberately pre-created ledger entry.

        walletService.releaseFunds(
            buyerId,
            money("200")
        );

        assertThrows(
            IllegalStateException.class,
            () -> walletService.settleTrade(
                buyerId,
                sellerId,
                money("3500"),
                money("3480"),
                4,
                referenceId
            )
        );

        // Wallet changes must be rolled back.

        assertWallet(
            buyerId,
            "965200",
            "34800"
        );

        assertWallet(
            sellerId,
            "1000000",
            "0"
        );

        // Settlement ledger transaction must
        // also be rolled back.

        assertEquals(
            0,
            transactionCount(
                "TRADE_SETTLEMENT:" + referenceId
            )
        );

        assertEquals(
            1,
            transactionCount(
                "TRADE_REFUND:" + referenceId
            )
        );

        assertLedgerMatchesWallet(
            buyerId,
            buyerWalletId
        );

        assertLedgerMatchesWallet(
            sellerId,
            sellerWalletId
        );
    }


    // ==============================
    // TEST 7: INSUFFICIENT FUNDS
    // ==============================

    @Test
    void shouldRejectInsufficientLockedFunds() {

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> walletService.settleTrade(
                    buyerId,
                    sellerId,
                    money("3500"),
                    money("3500"),
                    20,
                    referenceId
                )
            );

        assertEquals(
            HttpStatus.CONFLICT,
            exception.getStatusCode()
        );

        assertWallet(
            buyerId,
            "965000",
            "35000"
        );

        assertWallet(
            sellerId,
            "1000000",
            "0"
        );

        assertEquals(
            0,
            transactionCount(
                "TRADE_SETTLEMENT:" + referenceId
            )
        );
    }


    // ==============================
    // TEST 8: MONEY CONSERVATION
    // ==============================

    @Test
    void shouldPreserveTotalFunds() {

        BigDecimal totalBefore =
            totalFunds(buyerId)
                .add(totalFunds(sellerId));

        walletService.settleTrade(
            buyerId,
            sellerId,
            money("3500"),
            money("3480"),
            10,
            referenceId
        );

        BigDecimal totalAfter =
            totalFunds(buyerId)
                .add(totalFunds(sellerId));

        assertEquals(
            0,
            totalBefore.compareTo(totalAfter)
        );

        assertMoney("2000000", totalAfter);
    }


    // ==============================
    // HELPER: CREATE TEST USER
    // ==============================

    private Long createUser(String name) {

        User user = new User();

        user.setFullName(name);

        user.setEmail(
            UUID.randomUUID() + "@test.tradex.local"
        );

        user.setPasswordHash("integration-test-only");

        return userRepository
            .saveAndFlush(user)
            .getId();
    }


    // ==============================
    // HELPER: RESERVE FUNDS
    // ==============================

    private void reserveBuyerFunds(String amount) {

        BigDecimal value = money(amount);

        walletService.reserveFunds(
            buyerId,
            value
        );

        ledgerService.recordFundReservation(
            buyerWalletId,
            value,
            "TEST_RESERVATION:" + referenceId
        );
    }


    // ==============================
    // HELPER: VERIFY WALLET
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
    // HELPER: LEDGER RECONCILIATION
    // ==============================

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
    // HELPER: TRANSACTION COUNT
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