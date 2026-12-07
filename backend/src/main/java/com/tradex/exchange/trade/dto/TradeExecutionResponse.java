package com.tradex.exchange.trade.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.tradex.exchange.order.model.OrderStatus;

public record TradeExecutionResponse(

    Long tradeId,

    Long stockId,

    Long buyOrderId,

    Long sellOrderId,

    Long buyerId,

    Long sellerId,

    BigDecimal executionPrice,

    long executionQuantity,

    BigDecimal tradeValue,

    BigDecimal refundAmount,

    long buyOrderFilledQuantity,

    long buyOrderRemainingQuantity,

    OrderStatus buyOrderStatus,

    long sellOrderFilledQuantity,

    long sellOrderRemainingQuantity,

    OrderStatus sellOrderStatus,

    BigDecimal stockCurrentPrice,

    long stockTotalVolume,

    Instant executedAt

) {}