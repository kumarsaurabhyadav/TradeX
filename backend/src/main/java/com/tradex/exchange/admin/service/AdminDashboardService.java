package com.tradex.exchange.admin.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.admin.dto.AdminDashboardResponse;
import com.tradex.exchange.admin.repository.AdminStatisticsRepository;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardService {

    private static final ZoneId MARKET_ZONE =
        ZoneId.of("Asia/Kolkata");

    private final AdminStatisticsRepository statisticsRepository;


    // ==========================================
    // ADMIN DASHBOARD OVERVIEW
    // ==========================================

    public AdminDashboardResponse getDashboard() {

        Instant generatedAt = Instant.now();

        LocalDate today = generatedAt
            .atZone(MARKET_ZONE)
            .toLocalDate();

        Instant startOfToday = today
            .atStartOfDay(MARKET_ZONE)
            .toInstant();

        Instant startOfTomorrow = today
            .plusDays(1)
            .atStartOfDay(MARKET_ZONE)
            .toInstant();


        return new AdminDashboardResponse(

            getUserStatistics(
                startOfToday,
                startOfTomorrow
            ),

            getStockStatistics(),

            getOrderStatistics(
                startOfToday,
                startOfTomorrow
            ),

            getTradeStatistics(
                startOfToday,
                startOfTomorrow
            ),

            getWalletStatistics(),

            generatedAt

        );

    }


    // ==========================================
    // USER STATISTICS
    // ==========================================

    private AdminDashboardResponse.UserStatistics
        getUserStatistics(

            Instant from,

            Instant to

        ) {

        return new AdminDashboardResponse.UserStatistics(

            statisticsRepository.countUsers(),

            statisticsRepository.countUsersByRole(
                UserRole.ADMIN
            ),

            statisticsRepository.countUsersByRole(
                UserRole.TRADER
            ),

            statisticsRepository.countUsersByRoleAndStatus(
                UserRole.TRADER,
                UserStatus.ACTIVE
            ),

            statisticsRepository.countUsersByRoleAndStatus(
                UserRole.TRADER,
                UserStatus.SUSPENDED
            ),

            statisticsRepository.countUsersByRoleAndStatus(
                UserRole.TRADER,
                UserStatus.INACTIVE
            ),

            statisticsRepository.countNewTraders(
                from,
                to
            )

        );

    }


    // ==========================================
    // STOCK STATISTICS
    // ==========================================

    private AdminDashboardResponse.StockStatistics
        getStockStatistics() {

        return new AdminDashboardResponse.StockStatistics(

            statisticsRepository.countStocks(),

            statisticsRepository.countStocksByStatus(
                StockStatus.ACTIVE
            ),

            statisticsRepository.countStocksByStatus(
                StockStatus.INACTIVE
            ),

            statisticsRepository.countStocksByStatus(
                StockStatus.HALTED
            ),

            statisticsRepository.countStocksByStatus(
                StockStatus.DELISTED
            ),

            statisticsRepository.countMarketInstruments()

        );

    }


    // ==========================================
    // ORDER STATISTICS
    // ==========================================

    private AdminDashboardResponse.OrderStatistics
        getOrderStatistics(

            Instant from,

            Instant to

        ) {

        return new AdminDashboardResponse.OrderStatistics(

            statisticsRepository.countPaperOrders(),

            statisticsRepository.countPaperOrdersByStatus(
                PaperOrderStatus.PENDING
            ),

            statisticsRepository.countPaperOrdersByStatus(
                PaperOrderStatus.OPEN
            ),

            statisticsRepository.countPaperOrdersByStatus(
                PaperOrderStatus.FILLED
            ),

            statisticsRepository.countPaperOrdersByStatus(
                PaperOrderStatus.CANCELLED
            ),

            statisticsRepository.countPaperOrdersByStatus(
                PaperOrderStatus.REJECTED
            ),

            statisticsRepository.countPaperOrdersBetween(
                from,
                to
            )

        );

    }


    // ==========================================
    // TRADE STATISTICS
    // ==========================================

    private AdminDashboardResponse.TradeStatistics
        getTradeStatistics(

            Instant from,

            Instant to

        ) {

        return new AdminDashboardResponse.TradeStatistics(

            statisticsRepository.countPaperTrades(),

            statisticsRepository.countPaperTradesBetween(
                from,
                to
            ),

            statisticsRepository.sumPaperTradeValue(),

            statisticsRepository.sumPaperTradeValueBetween(
                from,
                to
            )

        );

    }


    // ==========================================
    // WALLET STATISTICS
    // ==========================================

    private AdminDashboardResponse.WalletStatistics
        getWalletStatistics() {

        BigDecimal availableBalance =
            statisticsRepository.sumAvailableBalance();

        BigDecimal lockedBalance =
            statisticsRepository.sumLockedBalance();

        return new AdminDashboardResponse.WalletStatistics(

            statisticsRepository.countWallets(),

            availableBalance,

            lockedBalance,

            availableBalance.add(lockedBalance)

        );

    }

}