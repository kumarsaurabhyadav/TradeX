package com.tradex.exchange.trade.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.trade.model.Trade;

public record MyTradeResponse(

    Long tradeId,

    Long stockId,

    Long orderId,

    OrderSide side,

    BigDecimal price,

    long quantity,

    BigDecimal tradeValue,

    Instant executedAt

) {

    public static MyTradeResponse from(
        Trade trade,
        Long userId
    ) {

        boolean isBuyer =
            trade.getBuyerId().equals(userId);

        boolean isSeller =
            trade.getSellerId().equals(userId);

        if (!isBuyer && !isSeller) {

            throw new IllegalArgumentException(
                "User is not a trade participant"
            );
        }

        return new MyTradeResponse(

            trade.getId(),

            trade.getStockId(),

            isBuyer
                ? trade.getBuyOrderId()
                : trade.getSellOrderId(),

            isBuyer
                ? OrderSide.BUY
                : OrderSide.SELL,

            trade.getPrice(),

            trade.getQuantity(),

            trade.getTradeValue(),

            trade.getExecutedAt()
        );
    }
}