package com.tradex.exchange.ledger.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.ledger.dto.LedgerResponse;
import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.model.EntryType;
import com.tradex.exchange.ledger.model.LedgerEntry;
import com.tradex.exchange.ledger.model.TransactionType;
import com.tradex.exchange.ledger.repository.LedgerRepository;

@Service
@Transactional(readOnly = true)
public class LedgerService {

    private final LedgerRepository ledgerRepository;

    private final JdbcTemplate jdbcTemplate;

    public LedgerService(
        LedgerRepository ledgerRepository,
        JdbcTemplate jdbcTemplate
    ) {

        this.ledgerRepository = ledgerRepository;
        this.jdbcTemplate = jdbcTemplate;
    }


    // ==========================================
    // INITIAL VIRTUAL FUNDING
    // ==========================================

    @Transactional
    public UUID recordInitialFunding(
        Long walletId,
        BigDecimal amount
    ) {

        return recordTransfer(

            "INITIAL_FUNDING:" + walletId,

            TransactionType.INITIAL_FUNDING,

            null,
            AccountType.SYSTEM_FUNDING,

            walletId,
            AccountType.AVAILABLE_FUNDS,

            amount,

            "Initial virtual trading balance"
        );
    }


    // ==========================================
    // FUND RESERVATION
    // ==========================================

    @Transactional
    public UUID recordFundReservation(
        Long walletId,
        BigDecimal amount,
        String referenceId
    ) {

        return recordTransfer(

            referenceId,

            TransactionType.FUND_RESERVATION,

            walletId,
            AccountType.AVAILABLE_FUNDS,

            walletId,
            AccountType.LOCKED_FUNDS,

            amount,

            "Funds reserved for buy order"
        );
    }


    // ==========================================
    // FUND RELEASE
    // ==========================================

    @Transactional
    public UUID recordFundRelease(
        Long walletId,
        BigDecimal amount,
        String referenceId
    ) {

        return recordTransfer(

            referenceId,

            TransactionType.FUND_RELEASE,

            walletId,
            AccountType.LOCKED_FUNDS,

            walletId,
            AccountType.AVAILABLE_FUNDS,

            amount,

            "Reserved funds released"
        );
    }


    // ==========================================
    // LEGACY TRADE SETTLEMENT
    // ==========================================

    @Transactional
    public UUID recordTradeSettlement(
        Long buyerWalletId,
        Long sellerWalletId,
        BigDecimal amount,
        String referenceId
    ) {

        return recordTransfer(

            referenceId,

            TransactionType.TRADE_SETTLEMENT,

            buyerWalletId,
            AccountType.LOCKED_FUNDS,

            sellerWalletId,
            AccountType.AVAILABLE_FUNDS,

            amount,

            "Trade settlement"
        );
    }


    // ==========================================
    // PAPER MARKET BUY SETTLEMENT
    // ==========================================

    @Transactional
    public UUID recordPaperMarketBuySettlement(
        Long walletId,
        Long paperOrderId,
        BigDecimal amount
    ) {

        return recordPaperBuySettlement(

            walletId,

            paperOrderId,

            AccountType.AVAILABLE_FUNDS,

            amount
        );
    }


    // ==========================================
    // PAPER LIMIT BUY SETTLEMENT
    // ==========================================

    @Transactional
    public UUID recordPaperLimitBuySettlement(
        Long walletId,
        Long paperOrderId,
        BigDecimal amount
    ) {

        return recordPaperBuySettlement(

            walletId,

            paperOrderId,

            AccountType.LOCKED_FUNDS,

            amount
        );
    }


    // ==========================================
    // COMMON PAPER BUY SETTLEMENT
    // ==========================================

    private UUID recordPaperBuySettlement(

        Long walletId,

        Long paperOrderId,

        AccountType sourceAccount,

        BigDecimal amount

    ) {

        validatePaperSettlementIdentity(
            walletId,
            paperOrderId
        );

        return recordTransfer(

            "PAPER_SETTLEMENT:" + paperOrderId,

            TransactionType.PAPER_BUY_SETTLEMENT,

            walletId,
            sourceAccount,

            null,
            AccountType.PAPER_MARKET_CLEARING,

            amount,

            "Paper BUY settlement for order "
                + paperOrderId
        );
    }


    // ==========================================
    // PAPER SELL SETTLEMENT
    // ==========================================

    @Transactional
    public UUID recordPaperSellSettlement(

        Long walletId,

        Long paperOrderId,

        BigDecimal amount

    ) {

        validatePaperSettlementIdentity(
            walletId,
            paperOrderId
        );

        return recordTransfer(

            "PAPER_SETTLEMENT:" + paperOrderId,

            TransactionType.PAPER_SELL_SETTLEMENT,

            null,
            AccountType.PAPER_MARKET_CLEARING,

            walletId,
            AccountType.AVAILABLE_FUNDS,

            amount,

            "Paper SELL settlement for order "
                + paperOrderId
        );
    }


    // ==========================================
    // PAPER SETTLEMENT VALIDATION
    // ==========================================

    private void validatePaperSettlementIdentity(

        Long walletId,

        Long paperOrderId

    ) {

        if (walletId == null || walletId <= 0) {

            throw new IllegalArgumentException(
                "Valid wallet ID is required"
            );
        }

        if (paperOrderId == null || paperOrderId <= 0) {

            throw new IllegalArgumentException(
                "Valid paper order ID is required"
            );
        }
    }


    // ==========================================
    // CORE DOUBLE-ENTRY OPERATION
    // ==========================================

    private UUID recordTransfer(

        String referenceId,

        TransactionType transactionType,

        Long debitWalletId,
        AccountType debitAccount,

        Long creditWalletId,
        AccountType creditAccount,

        BigDecimal amount,

        String description

    ) {

        amount = validateAmount(amount);

        if (referenceId == null ||
            referenceId.isBlank() ||
            referenceId.length() > 150) {

            throw new IllegalArgumentException(
                "Invalid transaction reference"
            );
        }

        UUID transactionId = UUID.randomUUID();

        int inserted = jdbcTemplate.update(
            """
            INSERT INTO ledger_transactions (
                id,
                reference_id,
                transaction_type,
                amount
            )
            VALUES (?, ?, ?, ?)
            ON CONFLICT (reference_id) DO NOTHING
            """,

            transactionId,
            referenceId,
            transactionType.name(),
            amount
        );

        if (inserted == 0) {

            throw new IllegalStateException(
                "Duplicate ledger transaction: "
                    + referenceId
            );
        }

        LedgerEntry debitEntry = createEntry(

            transactionId,
            debitWalletId,
            debitAccount,
            EntryType.DEBIT,
            amount,
            description
        );

        LedgerEntry creditEntry = createEntry(

            transactionId,
            creditWalletId,
            creditAccount,
            EntryType.CREDIT,
            amount,
            description
        );

        ledgerRepository.saveAllAndFlush(
            List.of(debitEntry, creditEntry)
        );

        return transactionId;
    }


    // ==========================================
    // CREATE LEDGER ENTRY
    // ==========================================

    private LedgerEntry createEntry(

        UUID transactionId,

        Long walletId,

        AccountType accountType,

        EntryType entryType,

        BigDecimal amount,

        String description

    ) {

        LedgerEntry entry = new LedgerEntry();

        entry.setTransactionId(transactionId);

        entry.setWalletId(walletId);

        entry.setAccountType(accountType);

        entry.setEntryType(entryType);

        entry.setAmount(amount);

        entry.setDescription(description);

        return entry;
    }


    // ==========================================
    // WALLET HISTORY
    // ==========================================

    public Page<LedgerResponse> getWalletHistory(
        Long walletId,
        Pageable pageable
    ) {

        return ledgerRepository
            .findByWalletId(walletId, pageable)
            .map(LedgerResponse::from);
    }


    // ==========================================
    // ACCOUNT BALANCE
    // ==========================================

    public BigDecimal getAccountBalance(

        Long walletId,

        AccountType accountType

    ) {

        return ledgerRepository.calculateAccountBalance(
            walletId,
            accountType
        );
    }


    // ==========================================
    // AMOUNT VALIDATION
    // ==========================================

    private BigDecimal validateAmount(
        BigDecimal amount
    ) {

        if (amount == null || amount.signum() <= 0) {

            throw new IllegalArgumentException(
                "Amount must be greater than zero"
            );
        }

        BigDecimal normalized = amount.setScale(
            2,
            RoundingMode.UNNECESSARY
        );

        if (normalized.precision() > 19) {

            throw new IllegalArgumentException(
                "Amount exceeds supported limit"
            );
        }

        return normalized;
    }
}