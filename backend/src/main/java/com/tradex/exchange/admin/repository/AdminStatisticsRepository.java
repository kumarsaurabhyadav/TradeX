package com.tradex.exchange.admin.repository;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.stereotype.Repository;

import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.stock.model.InstrumentSource;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;


@Repository
@RequiredArgsConstructor
public class AdminStatisticsRepository {

    private final EntityManager entityManager;


    // ==========================================
    // USER STATISTICS
    // ==========================================

    public long countUsers() {

        return entityManager.createQuery(
            """
            SELECT COUNT(u)
            FROM User u
            """,
            Long.class
        ).getSingleResult();

    }


    public long countUsersByRole(UserRole role) {

        return entityManager.createQuery(
            """
            SELECT COUNT(u)
            FROM User u
            WHERE u.role = :role
            """,
            Long.class
        )
        .setParameter("role", role)
        .getSingleResult();

    }


    public long countUsersByRoleAndStatus(

        UserRole role,

        UserStatus status

    ) {

        return entityManager.createQuery(
            """
            SELECT COUNT(u)
            FROM User u
            WHERE u.role = :role
            AND u.status = :status
            """,
            Long.class
        )
        .setParameter("role", role)
        .setParameter("status", status)
        .getSingleResult();

    }


    public long countNewTraders(

        Instant from,

        Instant to

    ) {

        return entityManager.createQuery(
            """
            SELECT COUNT(u)
            FROM User u
            WHERE u.role = :role
            AND u.createdAt >= :from
            AND u.createdAt < :to
            """,
            Long.class
        )
        .setParameter("role", UserRole.TRADER)
        .setParameter("from", from)
        .setParameter("to", to)
        .getSingleResult();

    }


    // ==========================================
    // STOCK STATISTICS
    // ==========================================

    public long countStocks() {

        return entityManager.createQuery(
            """
            SELECT COUNT(s)
            FROM Stock s
            """,
            Long.class
        ).getSingleResult();

    }


    public long countStocksByStatus(StockStatus status) {

        return entityManager.createQuery(
            """
            SELECT COUNT(s)
            FROM Stock s
            WHERE s.status = :status
            """,
            Long.class
        )
        .setParameter("status", status)
        .getSingleResult();

    }


    public long countMarketInstruments() {

        return entityManager.createQuery(
            """
            SELECT COUNT(s)
            FROM Stock s
            WHERE s.instrumentSource = :source
            """,
            Long.class
        )
        .setParameter(
            "source",
            InstrumentSource.ANGEL_ONE
        )
        .getSingleResult();

    }


    // ==========================================
    // PAPER ORDER STATISTICS
    // ==========================================

    public long countPaperOrders() {

        return entityManager.createQuery(
            """
            SELECT COUNT(o)
            FROM PaperOrder o
            """,
            Long.class
        ).getSingleResult();

    }


    public long countPaperOrdersByStatus(
        PaperOrderStatus status
    ) {

        return entityManager.createQuery(
            """
            SELECT COUNT(o)
            FROM PaperOrder o
            WHERE o.status = :status
            """,
            Long.class
        )
        .setParameter("status", status)
        .getSingleResult();

    }


    public long countPaperOrdersBetween(

        Instant from,

        Instant to

    ) {

        return entityManager.createQuery(
            """
            SELECT COUNT(o)
            FROM PaperOrder o
            WHERE o.createdAt >= :from
            AND o.createdAt < :to
            """,
            Long.class
        )
        .setParameter("from", from)
        .setParameter("to", to)
        .getSingleResult();

    }


    // ==========================================
    // PAPER TRADE STATISTICS
    // ==========================================

    public long countPaperTrades() {

        return entityManager.createQuery(
            """
            SELECT COUNT(t)
            FROM PaperTrade t
            """,
            Long.class
        ).getSingleResult();

    }


    public long countPaperTradesBetween(

        Instant from,

        Instant to

    ) {

        return entityManager.createQuery(
            """
            SELECT COUNT(t)
            FROM PaperTrade t
            WHERE t.executedAt >= :from
            AND t.executedAt < :to
            """,
            Long.class
        )
        .setParameter("from", from)
        .setParameter("to", to)
        .getSingleResult();

    }


    public BigDecimal sumPaperTradeValue() {

        BigDecimal result = entityManager.createQuery(
            """
            SELECT SUM(t.tradeValue)
            FROM PaperTrade t
            """,
            BigDecimal.class
        ).getSingleResult();

        return zeroIfNull(result);

    }


    public BigDecimal sumPaperTradeValueBetween(

        Instant from,

        Instant to

    ) {

        BigDecimal result = entityManager.createQuery(
            """
            SELECT SUM(t.tradeValue)
            FROM PaperTrade t
            WHERE t.executedAt >= :from
            AND t.executedAt < :to
            """,
            BigDecimal.class
        )
        .setParameter("from", from)
        .setParameter("to", to)
        .getSingleResult();

        return zeroIfNull(result);

    }


    // ==========================================
    // WALLET STATISTICS
    // ==========================================

    public long countWallets() {

        return entityManager.createQuery(
            """
            SELECT COUNT(w)
            FROM Wallet w
            """,
            Long.class
        ).getSingleResult();

    }


    public BigDecimal sumAvailableBalance() {

        BigDecimal result = entityManager.createQuery(
            """
            SELECT SUM(w.availableBalance)
            FROM Wallet w
            """,
            BigDecimal.class
        ).getSingleResult();

        return zeroIfNull(result);

    }


    public BigDecimal sumLockedBalance() {

        BigDecimal result = entityManager.createQuery(
            """
            SELECT SUM(w.lockedBalance)
            FROM Wallet w
            """,
            BigDecimal.class
        ).getSingleResult();

        return zeroIfNull(result);

    }


    // ==========================================
    // NULL SAFE FINANCIAL VALUES
    // ==========================================

    private BigDecimal zeroIfNull(BigDecimal value) {

        return value == null
            ? BigDecimal.ZERO
            : value;

    }

}