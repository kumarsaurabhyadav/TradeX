package com.tradex.exchange.ledger.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PaperLedgerIntegrationTest {

    @Autowired
    private LedgerService ledgerService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long walletId;

    private Long paperOrderId;

    private static final BigDecimal AMOUNT =
        new BigDecimal("11500.00");


    // ==========================================
    // TEST FIXTURES
    // ==========================================

    @BeforeEach
    void setUp() {

        assertEquals(
            "tradex_test_db",
            jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
            )
        );

        Long userId = jdbcTemplate.queryForObject(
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
            "Paper Ledger Test User",
            UUID.randomUUID() + "@test.tradex.local",
            "integration-test-only"
        );

        walletId = jdbcTemplate.queryForObject(
            """
            INSERT INTO wallets (
                user_id,
                available_balance,
                locked_balance,
                currency
            )
            VALUES (?, ?, ?, 'INR')
            RETURNING id
            """,
            Long.class,
            userId,
            new BigDecimal("1000000.00"),
            BigDecimal.ZERO
        );

        paperOrderId =
            Long.MAX_VALUE
            - UUID.randomUUID()
                .getLeastSignificantBits()
                % 1000000L
            - 1000000L;
    }


    // ==========================================
    // TEST 1: MARKET BUY
    // ==========================================

    @Test
    void shouldRecordPaperMarketBuySettlement() {

        UUID transactionId =
            ledgerService.recordPaperMarketBuySettlement(
                walletId,
                paperOrderId,
                AMOUNT
            );

        assertNotNull(transactionId);

        assertTransactionType(
            transactionId,
            "PAPER_BUY_SETTLEMENT"
        );

        assertEntry(
            transactionId,
            "DEBIT",
            "AVAILABLE_FUNDS",
            walletId,
            AMOUNT
        );

        assertEntry(
            transactionId,
            "CREDIT",
            "PAPER_MARKET_CLEARING",
            null,
            AMOUNT
        );
    }


    // ==========================================
    // TEST 2: LIMIT BUY
    // ==========================================

    @Test
    void shouldRecordPaperLimitBuySettlement() {

        UUID transactionId =
            ledgerService.recordPaperLimitBuySettlement(
                walletId,
                paperOrderId,
                AMOUNT
            );

        assertTransactionType(
            transactionId,
            "PAPER_BUY_SETTLEMENT"
        );

        assertEntry(
            transactionId,
            "DEBIT",
            "LOCKED_FUNDS",
            walletId,
            AMOUNT
        );

        assertEntry(
            transactionId,
            "CREDIT",
            "PAPER_MARKET_CLEARING",
            null,
            AMOUNT
        );
    }


    // ==========================================
    // TEST 3: SELL
    // ==========================================

    @Test
    void shouldRecordPaperSellSettlement() {

        UUID transactionId =
            ledgerService.recordPaperSellSettlement(
                walletId,
                paperOrderId,
                AMOUNT
            );

        assertTransactionType(
            transactionId,
            "PAPER_SELL_SETTLEMENT"
        );

        assertEntry(
            transactionId,
            "DEBIT",
            "PAPER_MARKET_CLEARING",
            null,
            AMOUNT
        );

        assertEntry(
            transactionId,
            "CREDIT",
            "AVAILABLE_FUNDS",
            walletId,
            AMOUNT
        );
    }


    // ==========================================
    // TEST 4: EXACTLY TWO ENTRIES
    // ==========================================

    @Test
    void shouldCreateExactlyTwoLedgerEntries() {

        UUID transactionId =
            ledgerService.recordPaperMarketBuySettlement(
                walletId,
                paperOrderId,
                AMOUNT
            );

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM ledger_entries
            WHERE transaction_id = ?
            """,
            Long.class,
            transactionId
        );

        assertEquals(2L, count.longValue());
    }


    // ==========================================
    // TEST 5: BALANCED DOUBLE ENTRY
    // ==========================================

    @Test
    void shouldMaintainBalancedDoubleEntry() {

        UUID transactionId =
            ledgerService.recordPaperSellSettlement(
                walletId,
                paperOrderId,
                AMOUNT
            );

        BigDecimal balance =
            jdbcTemplate.queryForObject(
                """
                SELECT SUM(
                    CASE
                        WHEN entry_type = 'CREDIT'
                            THEN amount
                        ELSE -amount
                    END
                )
                FROM ledger_entries
                WHERE transaction_id = ?
                """,
                BigDecimal.class,
                transactionId
            );

        assertEquals(
            0,
            BigDecimal.ZERO.compareTo(balance)
        );
    }


    // ==========================================
    // TEST 6: DUPLICATE SETTLEMENT
    // ==========================================

    @Test
    void shouldRejectDuplicatePaperSettlement() {

        ledgerService.recordPaperMarketBuySettlement(
            walletId,
            paperOrderId,
            AMOUNT
        );

        assertThrows(
            IllegalStateException.class,
            () -> ledgerService
                .recordPaperMarketBuySettlement(
                    walletId,
                    paperOrderId,
                    AMOUNT
                )
        );
    }


    // ==========================================
    // TEST 7: CROSS-METHOD DUPLICATE
    // ==========================================

    @Test
    void shouldRejectCrossMethodDuplicateSettlement() {

        ledgerService.recordPaperMarketBuySettlement(
            walletId,
            paperOrderId,
            AMOUNT
        );

        assertThrows(
            IllegalStateException.class,
            () -> ledgerService
                .recordPaperLimitBuySettlement(
                    walletId,
                    paperOrderId,
                    AMOUNT
                )
        );
    }


    // ==========================================
    // TEST 8: ZERO AMOUNT
    // ==========================================

    @Test
    void shouldRejectZeroSettlementAmount() {

        assertThrows(
            IllegalArgumentException.class,
            () -> ledgerService
                .recordPaperMarketBuySettlement(
                    walletId,
                    paperOrderId,
                    BigDecimal.ZERO
                )
        );
    }


    // ==========================================
    // TEST 9: NEGATIVE AMOUNT
    // ==========================================

    @Test
    void shouldRejectNegativeSettlementAmount() {

        assertThrows(
            IllegalArgumentException.class,
            () -> ledgerService
                .recordPaperSellSettlement(
                    walletId,
                    paperOrderId,
                    new BigDecimal("-100.00")
                )
        );
    }


    // ==========================================
    // TEST 10: INVALID PRECISION
    // ==========================================

    @Test
    void shouldRejectInvalidAmountPrecision() {

        assertThrows(
            ArithmeticException.class,
            () -> ledgerService
                .recordPaperMarketBuySettlement(
                    walletId,
                    paperOrderId,
                    new BigDecimal("100.123")
                )
        );
    }


    // ==========================================
    // TEST 11: INVALID WALLET ID
    // ==========================================

    @Test
    void shouldRejectInvalidWalletId() {

        assertThrows(
            IllegalArgumentException.class,
            () -> ledgerService
                .recordPaperMarketBuySettlement(
                    null,
                    paperOrderId,
                    AMOUNT
                )
        );
    }


    // ==========================================
    // TEST 12: INVALID ORDER ID
    // ==========================================

    @Test
    void shouldRejectInvalidPaperOrderId() {

        assertThrows(
            IllegalArgumentException.class,
            () -> ledgerService
                .recordPaperSellSettlement(
                    walletId,
                    0L,
                    AMOUNT
                )
        );
    }


    // ==========================================
    // ASSERT TRANSACTION TYPE
    // ==========================================

    private void assertTransactionType(

        UUID transactionId,

        String expectedType

    ) {

        Map<String, Object> transaction =
            jdbcTemplate.queryForMap(
                """
                SELECT
                    transaction_type,
                    reference_id,
                    amount
                FROM ledger_transactions
                WHERE id = ?
                """,
                transactionId
            );

        assertEquals(
            expectedType,
            transaction.get("transaction_type")
        );

        assertEquals(
            "PAPER_SETTLEMENT:" + paperOrderId,
            transaction.get("reference_id")
        );

        assertEquals(
            0,
            AMOUNT.compareTo(
                (BigDecimal) transaction.get("amount")
            )
        );
    }


    // ==========================================
    // ASSERT LEDGER ENTRY
    // ==========================================

    private void assertEntry(

        UUID transactionId,

        String entryType,

        String accountType,

        Long expectedWalletId,

        BigDecimal expectedAmount

    ) {

        List<Map<String, Object>> entries =
            jdbcTemplate.queryForList(
                """
                SELECT
                    wallet_id,
                    account_type,
                    entry_type,
                    amount
                FROM ledger_entries
                WHERE transaction_id = ?
                AND entry_type = ?
                """,
                transactionId,
                entryType
            );

        assertEquals(1, entries.size());

        Map<String, Object> entry = entries.get(0);

        assertEquals(
            expectedWalletId,
            entry.get("wallet_id")
        );

        assertEquals(
            accountType,
            entry.get("account_type")
        );

        assertEquals(
            entryType,
            entry.get("entry_type")
        );

        assertEquals(
            0,
            expectedAmount.compareTo(
                (BigDecimal) entry.get("amount")
            )
        );
    }
}