package com.tradex.exchange.stock.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

public record StockResponse(

    Long id,
    String symbol,
    String companyName,
    BigDecimal currentPrice,
    BigDecimal previousClose,
    long totalVolume,
    StockStatus status,
    Instant createdAt,
    Instant updatedAt

) {

    public static StockResponse from(Stock stock) {

        return new StockResponse(
            stock.getId(),
            stock.getSymbol(),
            stock.getCompanyName(),
            stock.getCurrentPrice(),
            stock.getPreviousClose(),
            stock.getTotalVolume(),
            stock.getStatus(),
            stock.getCreatedAt(),
            stock.getUpdatedAt()
        );
    }
}