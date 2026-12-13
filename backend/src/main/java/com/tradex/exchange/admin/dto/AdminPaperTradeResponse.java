package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.papertrading.model.PaperTrade;

public record AdminPaperTradeResponse(

    Long tradeId,
    Long orderId,
    Long userId,
    Long stockId,

    String userEmail,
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

    public static AdminPaperTradeResponse from(

        PaperTrade trade,
        String userEmail,
        String symbol

    ) {

        return new AdminPaperTradeResponse(

            trade.getId(),
            trade.getOrderId(),
            trade.getUserId(),
            trade.getStockId(),

            userEmail,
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