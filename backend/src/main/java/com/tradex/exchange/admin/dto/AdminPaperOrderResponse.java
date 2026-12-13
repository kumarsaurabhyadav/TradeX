package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;

public record AdminPaperOrderResponse(

    Long orderId,
    Long userId,
    Long stockId,

    String userEmail,
    String symbol,

    PaperOrderSide side,
    PaperOrderType orderType,
    PaperOrderStatus status,

    long quantity,
    long filledQuantity,
    long remainingQuantity,

    BigDecimal limitPrice,
    BigDecimal averageExecutionPrice,

    BigDecimal reservedAmount,
    long reservedQuantity,

    String rejectionReason,

    Instant createdAt,
    Instant updatedAt

) {

    public static AdminPaperOrderResponse from(

        PaperOrder order,
        String userEmail,
        String symbol

    ) {

        return new AdminPaperOrderResponse(

            order.getId(),
            order.getUserId(),
            order.getStockId(),

            userEmail,
            symbol,

            order.getSide(),
            order.getOrderType(),
            order.getStatus(),

            order.getQuantity(),
            order.getFilledQuantity(),
            order.getRemainingQuantity(),

            order.getLimitPrice(),
            order.getAverageExecutionPrice(),

            order.getReservedAmount(),
            order.getReservedQuantity(),

            order.getRejectionReason(),

            order.getCreatedAt(),
            order.getUpdatedAt()

        );

    }

}