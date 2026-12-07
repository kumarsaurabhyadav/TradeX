package com.tradex.exchange.portfolio.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "holdings",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_holdings_user_stock",
            columnNames = {"user_id", "stock_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Holding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(name = "available_quantity", nullable = false)
    private long availableQuantity = 0L;

    @Column(name = "locked_quantity", nullable = false)
    private long lockedQuantity = 0L;

    @Column(
        name = "average_buy_price",
        nullable = false,
        precision = 19,
        scale = 4
    )
    private BigDecimal averageBuyPrice =
        BigDecimal.ZERO;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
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
    public long getTotalQuantity() {

        return Math.addExact(
            availableQuantity,
            lockedQuantity
        );
    }

    @Transient
    public BigDecimal getInvestedValue() {

        return averageBuyPrice.multiply(
            BigDecimal.valueOf(getTotalQuantity())
        );
    }
}