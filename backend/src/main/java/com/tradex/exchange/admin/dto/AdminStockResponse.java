package com.tradex.exchange.admin.dto;

import java.time.Instant;

import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

public record AdminStockResponse(

    Long stockId,
    String symbol,
    String companyName,
    String exchange,
    String symbolToken,
    String tradingSymbol,
    InstrumentSource instrumentSource,
    StockStatus status,
    boolean marketInstrument,
    Instant instrumentSyncedAt,
    Instant createdAt,
    Instant updatedAt

) {

    public static AdminStockResponse from(Stock stock) {

        return new AdminStockResponse(

            stock.getId(),
            stock.getSymbol(),
            stock.getCompanyName(),
            stock.getExchange(),
            stock.getSymbolToken(),
            stock.getTradingSymbol(),
            stock.getInstrumentSource(),
            stock.getStatus(),
            stock.isMarketInstrument(),
            stock.getInstrumentSyncedAt(),
            stock.getCreatedAt(),
            stock.getUpdatedAt()

        );

    }

}