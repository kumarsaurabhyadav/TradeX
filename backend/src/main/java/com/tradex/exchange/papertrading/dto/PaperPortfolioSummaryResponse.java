package com.tradex.exchange.papertrading.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PaperPortfolioSummaryResponse(

    int totalHoldings,

    int valuedHoldings,

    int unavailableHoldings,

    int staleHoldings,

    BigDecimal totalInvestedValue,

    BigDecimal totalCurrentValue,

    BigDecimal totalUnrealizedPnl,

    BigDecimal totalRealizedPnl,

    BigDecimal totalPnl,

    BigDecimal returnPercentage,

    boolean valuationComplete,

    boolean containsStaleQuotes,

    Instant calculatedAt,

    List<PaperHoldingResponse> holdings

) {

    public PaperPortfolioSummaryResponse {

        holdings = List.copyOf(holdings);
    }
}