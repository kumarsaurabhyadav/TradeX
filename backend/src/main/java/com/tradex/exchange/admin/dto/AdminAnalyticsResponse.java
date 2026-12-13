package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AdminAnalyticsResponse(

    LocalDate fromDate,

    LocalDate toDate,

    String timezone,

    int days,

    long totalNewTraders,

    long totalOrders,

    long totalTrades,

    BigDecimal totalTradeValue,

    List<DailyActivity> dailyActivity,

    Instant generatedAt

) {

    public record DailyActivity(

        LocalDate date,

        long newTraders,

        long orders,

        long trades,

        BigDecimal tradeValue

    ) {}

}