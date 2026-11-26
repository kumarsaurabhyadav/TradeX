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
import com.tradex.exchange.ledger.model.*;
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

    // Record initial virtual funding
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

    // Record fund reservation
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

    // Record fund release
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

    // Record buyer-to-seller settlement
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

    // Core double-entry operation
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

        int inserted = jdbcTemplate.update("""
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
                "Duplicate ledger transaction: " + referenceId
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

    public Page<LedgerResponse> getWalletHistory(
        Long walletId,
        Pageable pageable
    ) {

        return ledgerRepository
                .findByWalletId(walletId, pageable)
                .map(LedgerResponse::from);
    }

    public BigDecimal getAccountBalance(
        Long walletId,
        AccountType accountType
    ) {

        return ledgerRepository.calculateAccountBalance(
            walletId,
            accountType
        );
    }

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