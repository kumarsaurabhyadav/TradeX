package com.tradex.exchange.trade.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.trade.model.Trade;

public record TradeResponse(

    Long tradeId,

    Long stockId,

    Long buyOrderId,

    Long sellOrderId,

    Long buyerId,

    Long sellerId,

    BigDecimal price,

    Long quantity,

    BigDecimal tradeValue,

    Instant executedAt

) {

    public static TradeResponse from(Trade trade) {

        return new TradeResponse(

            trade.getId(),

            trade.getStockId(),

            trade.getBuyOrderId(),

            trade.getSellOrderId(),

            trade.getBuyerId(),

            trade.getSellerId(),

            trade.getPrice(),

            trade.getQuantity(),

            trade.getTradeValue(),

            trade.getExecutedAt()
        );
    }
}