package com.tradex.exchange.stock.model;

import java.math.BigDecimal;
import java.time.Instant;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Stock {

    private Long id;

    private String symbol;

    private String companyName;

    private BigDecimal currentPrice;

    private BigDecimal previousClose;

    private long totalVolume = 0L;

    private StockStatus status = StockStatus.ACTIVE;

    private Instant createdAt;

    private Instant updatedAt;
}