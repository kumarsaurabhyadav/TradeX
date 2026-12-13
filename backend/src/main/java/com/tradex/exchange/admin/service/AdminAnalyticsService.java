package com.tradex.exchange.admin.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.admin.dto.AdminAnalyticsResponse;
import com.tradex.exchange.admin.repository.AdminAnalyticsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private static final ZoneId MARKET_ZONE =
        ZoneId.of("Asia/Kolkata");

    private static final int MAX_ANALYTICS_DAYS = 90;

    private final AdminAnalyticsRepository analyticsRepository;


    // ==========================================
    // PLATFORM ACTIVITY ANALYTICS
    // ==========================================

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public AdminAnalyticsResponse getAnalytics(
        int days
    ) {

        if (days < 1 || days > MAX_ANALYTICS_DAYS) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Analytics range must be between 1 and 90 days"

            );

        }

        Instant generatedAt = Instant.now();

        LocalDate today = generatedAt

            .atZone(MARKET_ZONE)

            .toLocalDate();

        LocalDate fromDate =
            today.minusDays(days - 1L);

        Instant from = fromDate

            .atStartOfDay(MARKET_ZONE)

            .toInstant();

        Instant to = today

            .plusDays(1)

            .atStartOfDay(MARKET_ZONE)

            .toInstant();


        Map<LocalDate, Long> dailyUsers =
            analyticsRepository.getDailyNewTraders(

                from,
                to

            );

        Map<LocalDate, Long> dailyOrders =
            analyticsRepository.getDailyOrders(

                from,
                to

            );

        Map<
            LocalDate,
            AdminAnalyticsRepository.TradeActivity
        > dailyTrades =
            analyticsRepository.getDailyTrades(

                from,
                to

            );


        List<AdminAnalyticsResponse.DailyActivity>
            activity = new ArrayList<>();

        long totalUsers = 0;

        long totalOrders = 0;

        long totalTrades = 0;

        BigDecimal totalTradeValue =
            BigDecimal.ZERO;


        // Include every date, even if no activity occurred.

        for (

            LocalDate date = fromDate;

            !date.isAfter(today);

            date = date.plusDays(1)

        ) {

            long users = dailyUsers.getOrDefault(
                date,
                0L
            );

            long orders = dailyOrders.getOrDefault(
                date,
                0L
            );

            var tradeActivity = dailyTrades.getOrDefault(

                date,

                new AdminAnalyticsRepository.TradeActivity(

                    0,

                    BigDecimal.ZERO

                )

            );

            activity.add(

                new AdminAnalyticsResponse.DailyActivity(

                    date,

                    users,

                    orders,

                    tradeActivity.totalTrades(),

                    tradeActivity.totalValue()

                )

            );

            totalUsers += users;

            totalOrders += orders;

            totalTrades += tradeActivity.totalTrades();

            totalTradeValue = totalTradeValue.add(

                tradeActivity.totalValue()

            );

        }

        return new AdminAnalyticsResponse(

            fromDate,

            today,

            MARKET_ZONE.getId(),

            days,

            totalUsers,

            totalOrders,

            totalTrades,

            totalTradeValue,

            List.copyOf(activity),

            generatedAt

        );

    }

}