package com.tradex.exchange.portfolio.dto;

import java.math.BigDecimal;
import java.util.List;

public record PortfolioResponse(

    Long userId,

    int totalHoldings,

    BigDecimal totalInvestedValue,

    BigDecimal totalCurrentValue,

    BigDecimal totalUnrealizedProfitLoss,

    BigDecimal overallReturnPercentage,

    List<HoldingResponse> holdings

) {}