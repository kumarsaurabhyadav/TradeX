package com.tradex.exchange.papertrading.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.papertrading.model.PaperTrade;

public record PaperTradeResponse(

    Long tradeId,

    Long orderId,

    Long userId,

    Long stockId,

    String symbol,

    PaperOrderSide side,

    BigDecimal executionPrice,

    long quantity,

    BigDecimal tradeValue,

    BigDecimal realizedPnl,

    PaperQuoteSource quoteSource,

    Instant quoteTimestamp,

    Instant executedAt

) {

    public static PaperTradeResponse from(
        PaperTrade trade,
        String symbol
    ) {

        return new PaperTradeResponse(

            trade.getId(),

            trade.getOrderId(),

            trade.getUserId(),

            trade.getStockId(),

            symbol,

            trade.getSide(),

            trade.getExecutionPrice(),

            trade.getQuantity(),

            trade.getTradeValue(),

            trade.getRealizedPnl(),

            trade.getQuoteSource(),

            trade.getQuoteTimestamp(),

            trade.getExecutedAt()
        );
    }
}