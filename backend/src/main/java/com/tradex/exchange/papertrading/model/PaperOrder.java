package com.tradex.exchange.papertrading.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "paper_orders",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_paper_order_user_client",
            columnNames = {
                "user_id",
                "client_order_id"
            }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class PaperOrder {

    // ==========================================
    // ORDER IDENTITY
    // ==========================================

    @Id
    @GeneratedValue(
        strategy = GenerationType.IDENTITY
    )
    private Long id;


    @Column(
        name = "user_id",
        nullable = false
    )
    private Long userId;


    @Column(
        name = "stock_id",
        nullable = false
    )
    private Long stockId;


    @Column(
        name = "client_order_id",
        nullable = false,
        length = 100
    )
    private String clientOrderId;


    // ==========================================
    // ORDER CLASSIFICATION
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        length = 10
    )
    private PaperOrderSide side;


    @Enumerated(EnumType.STRING)
    @Column(
        name = "order_type",
        nullable = false,
        length = 20
    )
    private PaperOrderType orderType;


    @Enumerated(EnumType.STRING)
    @Column(
        nullable = false,
        length = 30
    )
    private PaperOrderStatus status =
        PaperOrderStatus.PENDING;


    // ==========================================
    // ORDER PRICE AND QUANTITY
    // ==========================================

    @Column(
        name = "limit_price",
        precision = 19,
        scale = 2
    )
    private BigDecimal limitPrice;


    @Column(nullable = false)
    private long quantity;


    @Column(
        name = "filled_quantity",
        nullable = false
    )
    private long filledQuantity = 0L;


    @Column(
        name = "average_execution_price",
        precision = 19,
        scale = 2
    )
    private BigDecimal averageExecutionPrice;


    // ==========================================
    // FUND AND HOLDING RESERVATION
    // ==========================================

    @Column(
        name = "reserved_amount",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal reservedAmount =
        BigDecimal.ZERO;


    @Column(
        name = "reserved_quantity",
        nullable = false
    )
    private long reservedQuantity = 0L;


    // ==========================================
    // REJECTION DETAILS
    // ==========================================

    @Column(
        name = "rejection_reason",
        length = 500
    )
    private String rejectionReason;


    // ==========================================
    // AUDIT TIMESTAMPS
    // ==========================================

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


    // ==========================================
    // OPTIMISTIC LOCKING
    // ==========================================

    @Version
    @Column(nullable = false)
    private Long version;


    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;
    }


    @PreUpdate
    protected void onUpdate() {

        updatedAt = Instant.now();
    }


    // ==========================================
    // DOMAIN HELPER METHODS
    // ==========================================

    public boolean isBuyOrder() {

        return side == PaperOrderSide.BUY;
    }


    public boolean isSellOrder() {

        return side == PaperOrderSide.SELL;
    }


    public boolean isMarketOrder() {

        return orderType == PaperOrderType.MARKET;
    }


    public boolean isLimitOrder() {

        return orderType == PaperOrderType.LIMIT;
    }


    public boolean isOpen() {

        return status == PaperOrderStatus.OPEN;
    }


    public boolean isFilled() {

        return status == PaperOrderStatus.FILLED;
    }


    public boolean isTerminal() {

        return status != null
            && status.isTerminal();
    }


    public long getRemainingQuantity() {

        return quantity - filledQuantity;
    }
}