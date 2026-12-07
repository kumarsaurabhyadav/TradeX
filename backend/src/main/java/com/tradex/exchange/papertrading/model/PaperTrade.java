package com.tradex.exchange.papertrading.model;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Immutable
@Table(
    name = "paper_trades",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_paper_trade_order",
            columnNames = "order_id"
        )
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaperTrade {

    // ==========================================
    // TRADE IDENTITY
    // ==========================================

    @Id
    @GeneratedValue(
        strategy = GenerationType.IDENTITY
    )
    private Long id;


    @Column(
        name = "order_id",
        nullable = false,
        updatable = false
    )
    private Long orderId;


    @Column(
        name = "user_id",
        nullable = false,
        updatable = false
    )
    private Long userId;


    @Column(
        name = "stock_id",
        nullable = false,
        updatable = false
    )
    private Long stockId;


    // ==========================================
    // TRADE SIDE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        updatable = false,
        length = 10
    )
    private PaperOrderSide side;


    // ==========================================
    // EXECUTION DETAILS
    // ==========================================

    @Column(
        name = "execution_price",
        nullable = false,
        updatable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal executionPrice;


    @Column(
        nullable = false,
        updatable = false
    )
    private long quantity;


    @Column(
        name = "trade_value",
        nullable = false,
        updatable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal tradeValue;


    // ==========================================
    // REALIZED PROFIT AND LOSS
    // ==========================================

    @Column(
        name = "realized_pnl",
        updatable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal realizedPnl;


    // ==========================================
    // MARKET DATA AUDIT
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        name = "quote_source",
        nullable = false,
        updatable = false,
        length = 30
    )
    private PaperQuoteSource quoteSource;


    @Column(
        name = "quote_timestamp",
        nullable = false,
        updatable = false
    )
    private Instant quoteTimestamp;


    @Column(
        name = "executed_at",
        nullable = false,
        updatable = false
    )
    private Instant executedAt;


    // ==========================================
    // TRADE CONSTRUCTOR
    // ==========================================

    public PaperTrade(
        Long orderId,
        Long userId,
        Long stockId,
        PaperOrderSide side,
        BigDecimal executionPrice,
        long quantity,
        BigDecimal realizedPnl,
        PaperQuoteSource quoteSource,
        Instant quoteTimestamp,
        Instant executedAt
    ) {

        this.orderId = orderId;
        this.userId = userId;
        this.stockId = stockId;
        this.side = side;
        this.executionPrice = executionPrice;
        this.quantity = quantity;

        this.tradeValue = executionPrice.multiply(
            BigDecimal.valueOf(quantity)
        );

        this.realizedPnl = realizedPnl;
        this.quoteSource = quoteSource;
        this.quoteTimestamp = quoteTimestamp;
        this.executedAt = executedAt;
    }


    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        if (executedAt == null) {

            executedAt = Instant.now();
        }
    }


    // ==========================================
    // DOMAIN HELPER METHODS
    // ==========================================

    public boolean isBuyTrade() {

        return side == PaperOrderSide.BUY;
    }


    public boolean isSellTrade() {

        return side == PaperOrderSide.SELL;
    }
}