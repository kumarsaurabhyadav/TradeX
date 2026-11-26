package com.tradex.exchange.orderbook.model;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;

public record BookOrder(

    Long orderId,

    Long userId,

    Long stockId,

    OrderSide side,

    BigDecimal price,

    long remainingQuantity,

    Instant createdAt

) {

    public static BookOrder from(Order order) {

        return new BookOrder(

            order.getId(),

            order.getUserId(),

            order.getStockId(),

            order.getSide(),

            order.getPrice(),

            order.getRemainingQuantity(),

            order.getCreatedAt()
        );
    }
}