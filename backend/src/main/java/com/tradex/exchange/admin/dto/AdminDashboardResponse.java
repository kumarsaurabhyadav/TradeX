package com.tradex.exchange.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminDashboardResponse(

    UserStatistics users,

    StockStatistics stocks,

    OrderStatistics orders,

    TradeStatistics trades,

    WalletStatistics wallets,

    Instant generatedAt

) {

    public record UserStatistics(

        long totalUsers,

        long totalAdmins,

        long totalTraders,

        long activeTraders,

        long suspendedTraders,

        long inactiveTraders,

        long newTradersToday

    ) {}


    public record StockStatistics(

        long totalStocks,

        long activeStocks,

        long inactiveStocks,

        long haltedStocks,

        long delistedStocks,

        long marketInstruments

    ) {}


    public record OrderStatistics(

        long totalOrders,

        long pendingOrders,

        long openOrders,

        long filledOrders,

        long cancelledOrders,

        long rejectedOrders,

        long ordersToday

    ) {}


    public record TradeStatistics(

        long totalTrades,

        long tradesToday,

        BigDecimal totalTradeValue,

        BigDecimal todayTradeValue

    ) {}


    public record WalletStatistics(

        long totalWallets,

        BigDecimal totalAvailableBalance,

        BigDecimal totalLockedBalance,

        BigDecimal totalWalletBalance

    ) {}

}