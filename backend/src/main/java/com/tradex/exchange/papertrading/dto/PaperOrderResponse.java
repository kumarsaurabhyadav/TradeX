package com.tradex.exchange.papertrading.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;

public record PaperOrderResponse(

    Long orderId,

    Long userId,

    Long stockId,

    String symbol,

    String clientOrderId,

    PaperOrderSide side,

    PaperOrderType orderType,

    PaperOrderStatus status,

    BigDecimal limitPrice,

    long quantity,

    long filledQuantity,

    long remainingQuantity,

    BigDecimal averageExecutionPrice,

    BigDecimal reservedAmount,

    long reservedQuantity,

    String rejectionReason,

    Instant createdAt,

    Instant updatedAt

) {

    public static PaperOrderResponse from(
        PaperOrder order,
        String symbol
    ) {

        return new PaperOrderResponse(

            order.getId(),

            order.getUserId(),

            order.getStockId(),

            symbol,

            order.getClientOrderId(),

            order.getSide(),

            order.getOrderType(),

            order.getStatus(),

            order.getLimitPrice(),

            order.getQuantity(),

            order.getFilledQuantity(),

            order.getRemainingQuantity(),

            order.getAverageExecutionPrice(),

            order.getReservedAmount(),

            order.getReservedQuantity(),

            order.getRejectionReason(),

            order.getCreatedAt(),

            order.getUpdatedAt()
        );
    }
}