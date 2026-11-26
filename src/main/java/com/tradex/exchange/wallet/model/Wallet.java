package com.tradex.exchange.wallet.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "wallets")
@Getter
@Setter
@NoArgsConstructor
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "user_id",
        nullable = false,
        unique = true
    )
    private Long userId;

    @Column(
        name = "available_balance",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal availableBalance = BigDecimal.ZERO;

    @Column(
        name = "locked_balance",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal lockedBalance = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(
        name = "updated_at",
        nullable = false
    )
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    @Transient
    public BigDecimal getTotalBalance() {

        return availableBalance.add(lockedBalance);
    }
}