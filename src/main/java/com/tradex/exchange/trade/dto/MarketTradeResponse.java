package com.tradex.exchange.trade.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.trade.model.Trade;

public record MarketTradeResponse(

    Long tradeId,

    Long stockId,

    BigDecimal price,

    long quantity,

    BigDecimal tradeValue,

    Instant executedAt

) {

    public static MarketTradeResponse from(
        Trade trade
    ) {

        return new MarketTradeResponse(

            trade.getId(),

            trade.getStockId(),

            trade.getPrice(),

            trade.getQuantity(),

            trade.getTradeValue(),

            trade.getExecutedAt()
        );
    }
}