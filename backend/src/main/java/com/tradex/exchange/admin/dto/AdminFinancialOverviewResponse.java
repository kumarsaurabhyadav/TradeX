package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminFinancialOverviewResponse(

    String currency,

    long totalWallets,

    BigDecimal totalAvailableBalance,

    BigDecimal totalLockedBalance,

    BigDecimal totalWalletBalance,

    long totalExecutedTrades,

    BigDecimal totalExecutedTradeValue,

    Instant generatedAt

) {}