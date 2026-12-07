package com.tradex.exchange.order.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.model.OrderStatus;

public record OrderResponse(

    Long id,

    Long userId,

    Long stockId,

    String clientOrderId,

    OrderSide side,

    OrderType orderType,

    OrderStatus status,

    BigDecimal price,

    Long quantity,

    Long filledQuantity,

    Long remainingQuantity,

    BigDecimal totalOrderValue,

    BigDecimal remainingOrderValue,

    Instant createdAt,

    Instant updatedAt

) {

    public static OrderResponse from(Order order) {

        return new OrderResponse(

            order.getId(),

            order.getUserId(),

            order.getStockId(),

            order.getClientOrderId(),

            order.getSide(),

            order.getOrderType(),

            order.getStatus(),

            order.getPrice(),

            order.getQuantity(),

            order.getFilledQuantity(),

            order.getRemainingQuantity(),

            order.getTotalOrderValue(),

            order.getRemainingOrderValue(),

            order.getCreatedAt(),

            order.getUpdatedAt()
        );
    }
}