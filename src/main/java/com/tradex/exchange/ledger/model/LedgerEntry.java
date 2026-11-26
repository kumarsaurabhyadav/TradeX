package com.tradex.exchange.ledger.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "ledger_entries")
@Getter
@Setter
@NoArgsConstructor
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "transaction_id",
        nullable = false,
        updatable = false
    )
    private UUID transactionId;

    @Column(
        name = "wallet_id",
        updatable = false
    )
    private Long walletId;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "account_type",
        nullable = false,
        length = 30,
        updatable = false
    )
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "entry_type",
        nullable = false,
        length = 10,
        updatable = false
    )
    private EntryType entryType;

    @Column(
        nullable = false,
        precision = 19,
        scale = 2,
        updatable = false
    )
    private BigDecimal amount;

    @Column(
        length = 255,
        updatable = false
    )
    private String description;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        this.createdAt = Instant.now();
    }
}