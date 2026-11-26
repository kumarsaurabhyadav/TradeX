package com.tradex.exchange.ledger.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.model.EntryType;
import com.tradex.exchange.ledger.model.LedgerEntry;

public record LedgerResponse(

    Long id,

    UUID transactionId,

    Long walletId,

    AccountType accountType,

    EntryType entryType,

    BigDecimal amount,

    String description,

    Instant createdAt

) {

    public static LedgerResponse from(
        LedgerEntry entry
    ) {

        return new LedgerResponse(

            entry.getId(),

            entry.getTransactionId(),

            entry.getWalletId(),

            entry.getAccountType(),

            entry.getEntryType(),

            entry.getAmount(),

            entry.getDescription(),

            entry.getCreatedAt()
        );
    }
}