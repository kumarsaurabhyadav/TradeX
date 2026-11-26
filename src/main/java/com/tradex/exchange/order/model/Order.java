package com.tradex.exchange.order.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(
    name = "orders",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_user_client_order",
            columnNames = {"user_id", "client_order_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(
        name = "client_order_id",
        nullable = false,
        length = 100
    )
    private String clientOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OrderSide side;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "order_type",
        nullable = false,
        length = 20
    )
    private OrderType orderType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(
        nullable = false,
        precision = 19,
        scale = 4
    )
    private BigDecimal price;

    @Column(nullable = false)
    private Long quantity;

    @Column(name = "filled_quantity", nullable = false)
    private Long filledQuantity = 0L;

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
    public Long getRemainingQuantity() {

        return quantity - filledQuantity;
    }

    @Transient
    public BigDecimal getTotalOrderValue() {

        return price.multiply(
            BigDecimal.valueOf(quantity)
        );
    }

    @Transient
    public BigDecimal getRemainingOrderValue() {

        return price.multiply(
            BigDecimal.valueOf(getRemainingQuantity())
        );
    }
}