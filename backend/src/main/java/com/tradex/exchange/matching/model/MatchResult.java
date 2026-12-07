package com.tradex.exchange.matching.model;

import java.math.BigDecimal;

public record MatchResult(

    Long stockId,

    Long buyOrderId,

    Long sellOrderId,

    Long buyerId,

    Long sellerId,

    BigDecimal executionPrice,

    long executionQuantity,

    BigDecimal tradeValue

) {
}