package com.tradex.exchange.ledger.service;

import com.tradex.exchange.ledger.model.AccountType;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.service.WalletService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class LedgerSettlementIntegrationTest {

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long buyerId;
    private Long sellerId;

    private Long buyerWalletId;
    private Long sellerWalletId;

    private String referenceId;


    @BeforeEach
    void setUp() {

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        buyerId = createUser("Ledger Buyer");

        sellerId = createUser("Ledger Seller");

        buyerWalletId = walletService
            .createWallet(buyerId)
            .walletId();

        sellerWalletId = walletService
            .createWallet(sellerId)
            .walletId();

        referenceId = UUID.randomUUID().toString();

        walletService.reserveFunds(
            buyerId,
            money("35000")
        );

        ledgerService.recordFundReservation(
            buyerWalletId,
            money("35000"),
            "TEST_RESERVATION:" + referenceId
        );
    }


    // ==============================
    // TEST 1: SETTLEMENT TRANSACTION
    // ==============================

    @Test
    void shouldCreateTradeSettlementTransaction() {

        settle(10, "3500");

        String reference =
            "TRADE_SETTLEMENT:" + referenceId;

        String transactionType =
            jdbcTemplate.queryForObject(
                """
                SELECT transaction_type
                FROM ledger_transactions
                WHERE reference_id = ?
                """,
                String.class,
                reference
            );

        BigDecimal amount =
            jdbcTemplate.queryForObject(
                """
                SELECT amount
                FROM ledger_transactions
                WHERE reference_id = ?
                """,
                BigDecimal.class,
                reference
            );

        assertEquals(
            "TRADE_SETTLEMENT",
            transactionType
        );

        assertMoney("35000", amount);

        assertEquals(
            1L,
            transactionCount(reference)
        );
    }


    // ==============================
    // TEST 2: BUYER DEBIT
    // ==============================

    @Test
    void shouldDebitBuyerLockedFunds() {

        settle(10, "3500");

        LedgerRow debit = getEntry(
            "TRADE_SETTLEMENT:" + referenceId,
            "DEBIT"
        );

        assertEquals(
            buyerWalletId,
            debit.walletId()
        );

        assertEquals(
            "LOCKED_FUNDS",
            debit.accountType()
        );

        assertMoney(
            "35000",
            debit.amount()
        );
    }


    // ==============================
    // TEST 3: SELLER CREDIT
    // ==============================

    @Test
    void shouldCreditSellerAvailableFunds() {

        settle(10, "3500");

        LedgerRow credit = getEntry(
            "TRADE_SETTLEMENT:" + referenceId,
            "CREDIT"
        );

        assertEquals(
            sellerWalletId,
            credit.walletId()
        );

        assertEquals(
            "AVAILABLE_FUNDS",
            credit.accountType()
        );

        assertMoney(
            "35000",
            credit.amount()
        );
    }


    // ==============================
    // TEST 4: DOUBLE ENTRY BALANCE
    // ==============================

    @Test
    void shouldCreateBalancedDoubleEntryTransaction() {

        settle(10, "3500");

        String reference =
            "TRADE_SETTLEMENT:" + referenceId;

        List<LedgerRow> entries =
            getEntries(reference);

        assertEquals(
            2,
            entries.size()
        );

        LedgerRow debit =
            getEntry(reference, "DEBIT");

        LedgerRow credit =
            getEntry(reference, "CREDIT");

        assertEquals(
            0,
            debit.amount().compareTo(
                credit.amount()
            )
        );

        assertMoney(
            "35000",
            debit.amount()
        );
    }


    // ==============================
    // TEST 5: PRICE IMPROVEMENT REFUND
    // ==============================

    @Test
    void shouldRecordPriceImprovementRefund() {

        settle(10, "3480");

        String settlementReference =
            "TRADE_SETTLEMENT:" + referenceId;

        String refundReference =
            "TRADE_REFUND:" + referenceId;

        LedgerRow tradeDebit =
            getEntry(
                settlementReference,
                "DEBIT"
            );

        LedgerRow tradeCredit =
            getEntry(
                settlementReference,
                "CREDIT"
            );

        LedgerRow refundDebit =
            getEntry(
                refundReference,
                "DEBIT"
            );

        LedgerRow refundCredit =
            getEntry(
                refundReference,
                "CREDIT"
            );

        assertMoney(
            "34800",
            tradeDebit.amount()
        );

        assertMoney(
            "34800",
            tradeCredit.amount()
        );

        assertEquals(
            buyerWalletId,
            refundDebit.walletId()
        );

        assertEquals(
            buyerWalletId,
            refundCredit.walletId()
        );

        assertEquals(
            "LOCKED_FUNDS",
            refundDebit.accountType()
        );

        assertEquals(
            "AVAILABLE_FUNDS",
            refundCredit.accountType()
        );

        assertMoney(
            "200",
            refundDebit.amount()
        );

        assertMoney(
            "200",
            refundCredit.amount()
        );

        assertEquals(
            1L,
            transactionCount(refundReference)
        );

        assertEquals(
            "FUND_RELEASE",
            jdbcTemplate.queryForObject(
                """
                SELECT transaction_type
                FROM ledger_transactions
                WHERE reference_id = ?
                """,
                String.class,
                refundReference
            )
        );

        assertWalletReconciled(
            buyerId,
            buyerWalletId
        );

        assertWalletReconciled(
            sellerId,
            sellerWalletId
        );
    }


    // ==============================
    // TEST 6: NO UNNECESSARY REFUND
    // ==============================

    @Test
    void shouldNotCreateRefundWhenPricesAreEqual() {

        settle(10, "3500");

        assertEquals(
            0L,
            transactionCount(
                "TRADE_REFUND:" + referenceId
            )
        );

        assertEquals(
            1L,
            transactionCount(
                "TRADE_SETTLEMENT:" + referenceId
            )
        );
    }


    // ==============================
    // TEST 7: DUPLICATE PROTECTION
    // ==============================

    @Test
    void shouldPreventDuplicateLedgerSettlement() {

        settle(4, "3480");

        assertThrows(
            IllegalStateException.class,
            () -> settle(4, "3480")
        );

        assertEquals(
            1L,
            transactionCount(
                "TRADE_SETTLEMENT:" + referenceId
            )
        );

        assertEquals(
            1L,
            transactionCount(
                "TRADE_REFUND:" + referenceId
            )
        );

        WalletResponse buyer =
            walletService.getWallet(buyerId);

        WalletResponse seller =
            walletService.getWallet(sellerId);

        assertMoney(
            "965080",
            buyer.availableBalance()
        );

        assertMoney(
            "21000",
            buyer.lockedBalance()
        );

        assertMoney(
            "1013920",
            seller.availableBalance()
        );

        assertWalletReconciled(
            buyerId,
            buyerWalletId
        );

        assertWalletReconciled(
            sellerId,
            sellerWalletId
        );
    }


    // ==============================
    // TEST 8: MULTIPLE SETTLEMENTS
    // ==============================

    @Test
    void shouldReconcileAfterMultipleSettlements() {

        settle(4, "3480");

        referenceId =
            UUID.randomUUID().toString();

        settle(3, "3490");

        referenceId =
            UUID.randomUUID().toString();

        settle(3, "3500");

        WalletResponse buyer =
            walletService.getWallet(buyerId);

        WalletResponse seller =
            walletService.getWallet(sellerId);

        assertMoney(
            "965110",
            buyer.availableBalance()
        );

        assertMoney(
            "0",
            buyer.lockedBalance()
        );

        assertMoney(
            "1034890",
            seller.availableBalance()
        );

        assertWalletReconciled(
            buyerId,
            buyerWalletId
        );

        assertWalletReconciled(
            sellerId,
            sellerWalletId
        );

        BigDecimal total =
            buyer.availableBalance()
                .add(buyer.lockedBalance())
                .add(seller.availableBalance())
                .add(seller.lockedBalance());

        assertMoney(
            "2000000",
            total
        );
    }


    // ==============================
    // HELPER METHODS
    // ==============================

    private void settle(
        long quantity,
        String executionPrice
    ) {

        walletService.settleTrade(
            buyerId,
            sellerId,
            money("3500"),
            money(executionPrice),
            quantity,
            referenceId
        );
    }


    private List<LedgerRow> getEntries(
        String reference
    ) {

        return jdbcTemplate.query(
            """
            SELECT
                e.wallet_id,
                e.account_type,
                e.entry_type,
                e.amount
            FROM ledger_entries e
            JOIN ledger_transactions t
                ON e.transaction_id = t.id
            WHERE t.reference_id = ?
            """,
            (rs, rowNum) -> new LedgerRow(
                rs.getObject(
                    "wallet_id",
                    Long.class
                ),
                rs.getString("account_type"),
                rs.getString("entry_type"),
                rs.getBigDecimal("amount")
            ),
            reference
        );
    }


    private LedgerRow getEntry(
        String reference,
        String entryType
    ) {

        List<LedgerRow> entries =
            getEntries(reference)
                .stream()
                .filter(entry ->
                    entryType.equals(
                        entry.entryType()
                    )
                )
                .toList();

        assertEquals(
            1,
            entries.size()
        );

        return entries.getFirst();
    }


    private long transactionCount(
        String reference
    ) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM ledger_transactions
            WHERE reference_id = ?
            """,
            Long.class,
            reference
        );

        assertNotNull(count);

        return count;
    }


    private void assertWalletReconciled(
        Long userId,
        Long walletId
    ) {

        WalletResponse wallet =
            walletService.getWallet(userId);

        BigDecimal available =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.AVAILABLE_FUNDS
            );

        BigDecimal locked =
            ledgerService.getAccountBalance(
                walletId,
                AccountType.LOCKED_FUNDS
            );

        assertEquals(
            0,
            wallet.availableBalance()
                .compareTo(available)
        );

        assertEquals(
            0,
            wallet.lockedBalance()
                .compareTo(locked)
        );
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


    private record LedgerRow(

        Long walletId,

        String accountType,

        String entryType,

        BigDecimal amount

    ) {}
}