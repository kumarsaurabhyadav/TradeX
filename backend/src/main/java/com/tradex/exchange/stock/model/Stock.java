package com.tradex.exchange.stock.model;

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
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "stocks")
@Getter
@Setter
@NoArgsConstructor
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String symbol;

    @Column(
        name = "company_name",
        nullable = false,
        length = 150
    )
    private String companyName;

    // Market instrument identity

    @Column(length = 20)
    private String exchange;

    @Column(name = "symbol_token", length = 50)
    private String symbolToken;

    @Column(name = "trading_symbol", length = 100)
    private String tradingSymbol;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "instrument_source",
        nullable = false,
        length = 20
    )
    private InstrumentSource instrumentSource =
            InstrumentSource.INTERNAL;

    @Column(name = "instrument_synced_at")
    private Instant instrumentSyncedAt;

    // Legacy price fields
    // Optional for external market instruments

    @Column(
        name = "current_price",
        precision = 14,
        scale = 2
    )
    private BigDecimal currentPrice;

    @Column(
        name = "previous_close",
        precision = 14,
        scale = 2
    )
    private BigDecimal previousClose;

    @Column(name = "total_volume", nullable = false)
    private long totalVolume = 0L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockStatus status = StockStatus.ACTIVE;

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

    public boolean isMarketInstrument() {

        return instrumentSource ==
                InstrumentSource.ANGEL_ONE;
    }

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
}