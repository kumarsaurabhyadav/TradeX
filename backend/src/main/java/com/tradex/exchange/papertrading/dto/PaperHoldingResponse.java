package com.tradex.exchange.papertrading.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaperHoldingResponse(

    Long holdingId,

    Long stockId,

    String symbol,

    String companyName,

    String exchange,

    String symbolToken,

    long availableQuantity,

    long lockedQuantity,

    long totalQuantity,

    BigDecimal averageBuyPrice,

    BigDecimal currentPrice,

    BigDecimal investedValue,

    BigDecimal currentValue,

    BigDecimal unrealizedPnl,

    BigDecimal returnPercentage,

    Instant quoteFetchedAt,

    boolean staleQuote,

    boolean valuationAvailable

) {
}