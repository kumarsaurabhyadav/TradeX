package com.tradex.exchange.trade.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "trades")
@Getter
@Setter
@NoArgsConstructor
public class Trade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(name = "stock_id", nullable = false)
    private Long stockId;


    @Column(name = "buy_order_id", nullable = false)
    private Long buyOrderId;


    @Column(name = "sell_order_id", nullable = false)
    private Long sellOrderId;


    @Column(name = "buyer_id", nullable = false)
    private Long buyerId;


    @Column(name = "seller_id", nullable = false)
    private Long sellerId;


    @Column(
        nullable = false,
        precision = 19,
        scale = 4
    )
    private BigDecimal price;


    @Column(nullable = false)
    private Long quantity;


    @Column(
        name = "trade_value",
        nullable = false,
        precision = 38,
        scale = 4
    )
    private BigDecimal tradeValue;


    @Column(
        name = "executed_at",
        nullable = false,
        updatable = false
    )
    private Instant executedAt;


    @PrePersist
    protected void onCreate() {

        this.executedAt = Instant.now();

        this.tradeValue = price.multiply(
            BigDecimal.valueOf(quantity)
        );
    }
}