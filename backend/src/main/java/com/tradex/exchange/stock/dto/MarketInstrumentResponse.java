package com.tradex.exchange.stock.dto;

import java.time.Instant;

import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;

public record MarketInstrumentResponse(

    Long stockId,

    String symbol,

    String companyName,

    String exchange,

    String symbolToken,

    String tradingSymbol,

    InstrumentSource instrumentSource,

    StockStatus status,

    Instant instrumentSyncedAt,

    Instant createdAt

) {

    public static MarketInstrumentResponse from(
        Stock stock
    ) {

        return new MarketInstrumentResponse(

            stock.getId(),

            stock.getSymbol(),

            stock.getCompanyName(),

            stock.getExchange(),

            stock.getSymbolToken(),

            stock.getTradingSymbol(),

            stock.getInstrumentSource(),

            stock.getStatus(),

            stock.getInstrumentSyncedAt(),

            stock.getCreatedAt()
        );
    }
}