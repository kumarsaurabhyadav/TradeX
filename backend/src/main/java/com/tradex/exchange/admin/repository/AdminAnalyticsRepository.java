package com.tradex.exchange.admin.repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class AdminAnalyticsRepository {

    private final JdbcTemplate jdbcTemplate;


    // ==========================================
    // DAILY TRADER REGISTRATIONS
    // ==========================================

    public Map<LocalDate, Long> getDailyNewTraders(

        Instant from,
        Instant to

    ) {

        String sql = """
            SELECT
                CAST(
                    created_at AT TIME ZONE 'Asia/Kolkata'
                    AS DATE
                ) AS activity_date,
                COUNT(*) AS total
            FROM users
            WHERE role = 'TRADER'
              AND created_at >= ?
              AND created_at < ?
            GROUP BY 1
            ORDER BY 1
            """;

        return queryDailyCounts(
            sql,
            from,
            to
        );

    }


    // ==========================================
    // DAILY PAPER ORDERS
    // ==========================================

    public Map<LocalDate, Long> getDailyOrders(

        Instant from,
        Instant to

    ) {

        String sql = """
            SELECT
                CAST(
                    created_at AT TIME ZONE 'Asia/Kolkata'
                    AS DATE
                ) AS activity_date,
                COUNT(*) AS total
            FROM paper_orders
            WHERE created_at >= ?
              AND created_at < ?
            GROUP BY 1
            ORDER BY 1
            """;

        return queryDailyCounts(
            sql,
            from,
            to
        );

    }


    // ==========================================
    // DAILY PAPER TRADE STATISTICS
    // ==========================================

    public Map<LocalDate, TradeActivity> getDailyTrades(

        Instant from,
        Instant to

    ) {

        String sql = """
            SELECT
                CAST(
                    executed_at AT TIME ZONE 'Asia/Kolkata'
                    AS DATE
                ) AS activity_date,
                COUNT(*) AS total_trades,
                COALESCE(
                    SUM(trade_value),
                    0
                ) AS total_value
            FROM paper_trades
            WHERE executed_at >= ?
              AND executed_at < ?
            GROUP BY 1
            ORDER BY 1
            """;

        Map<LocalDate, TradeActivity> result =
            new HashMap<>();

        jdbcTemplate.query(

            sql,

            rs -> {

                LocalDate date = rs.getObject(

                    "activity_date",

                    LocalDate.class

                );

                result.put(

                    date,

                    new TradeActivity(

                        rs.getLong("total_trades"),

                        rs.getBigDecimal("total_value")

                    )

                );

            },

            Timestamp.from(from),

            Timestamp.from(to)

        );

        return result;

    }


    // ==========================================
    // COMMON DAILY COUNT QUERY
    // ==========================================

    private Map<LocalDate, Long> queryDailyCounts(

        String sql,

        Instant from,

        Instant to

    ) {

        Map<LocalDate, Long> result =
            new HashMap<>();

        jdbcTemplate.query(

            sql,

            rs -> {

                result.put(

                    rs.getObject(

                        "activity_date",

                        LocalDate.class

                    ),

                    rs.getLong("total")

                );

            },

            Timestamp.from(from),

            Timestamp.from(to)

        );

        return result;

    }


    public record TradeActivity(

        long totalTrades,

        BigDecimal totalValue

    ) {}

}