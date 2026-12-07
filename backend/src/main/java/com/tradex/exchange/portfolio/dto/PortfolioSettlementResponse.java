package com.tradex.exchange.portfolio.dto;

import java.math.BigDecimal;

public record PortfolioSettlementResponse(

    Long stockId,

    Long buyerId,

    Long sellerId,

    long executionQuantity,

    BigDecimal executionPrice,

    Long buyerHoldingId,

    Long sellerHoldingId,

    long buyerAvailableQuantity,

    long buyerLockedQuantity,

    long buyerTotalQuantity,

    BigDecimal buyerAverageBuyPrice,

    long sellerAvailableQuantity,

    long sellerLockedQuantity,

    long sellerTotalQuantity,

    BigDecimal sellerAverageBuyPrice

) {}