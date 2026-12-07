package com.tradex.exchange.papertrading.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperTrade;

public interface PaperTradeRepository
        extends Repository<PaperTrade, Long> {

    // ==========================================
    // TRADE PERSISTENCE
    // ==========================================

    <S extends PaperTrade> S save(S trade);

    <S extends PaperTrade> S saveAndFlush(S trade);


    // ==========================================
    // TRADE RETRIEVAL
    // ==========================================

    Optional<PaperTrade> findById(Long id);

    Optional<PaperTrade> findByIdAndUserId(
        Long id,
        Long userId
    );


    // ==========================================
    // ORDER EXECUTION VERIFICATION
    // ==========================================

    Optional<PaperTrade> findByOrderId(
        Long orderId
    );

    boolean existsByOrderId(
        Long orderId
    );


    // ==========================================
    // USER TRADE HISTORY
    // ==========================================

    Page<PaperTrade> findByUserIdOrderByExecutedAtDescIdDesc(
        Long userId,
        Pageable pageable
    );

    Page<PaperTrade> findByUserIdAndStockIdOrderByExecutedAtDescIdDesc(
        Long userId,
        Long stockId,
        Pageable pageable
    );

    Page<PaperTrade> findByUserIdAndSideOrderByExecutedAtDescIdDesc(
        Long userId,
        PaperOrderSide side,
        Pageable pageable
    );


    // ==========================================
    // TRADE COUNT
    // ==========================================

    long countByUserId(
        Long userId
    );


    // ==========================================
    // TOTAL REALIZED PROFIT AND LOSS
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(t.realizedPnl), 0)
        FROM PaperTrade t
        WHERE t.userId = :userId
          AND t.side = 'SELL'
        """)
    BigDecimal calculateTotalRealizedPnl(
        @Param("userId") Long userId
    );


    // ==========================================
    // REALIZED PNL BY STOCK
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(t.realizedPnl), 0)
        FROM PaperTrade t
        WHERE t.userId = :userId
          AND t.stockId = :stockId
          AND t.side = 'SELL'
        """)
    BigDecimal calculateRealizedPnlByStock(
        @Param("userId") Long userId,
        @Param("stockId") Long stockId
    );


    // ==========================================
    // REALIZED PNL BY DATE RANGE
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(t.realizedPnl), 0)
        FROM PaperTrade t
        WHERE t.userId = :userId
          AND t.side = 'SELL'
          AND t.executedAt >= :from
          AND t.executedAt < :to
        """)
    BigDecimal calculateRealizedPnlByDateRange(
        @Param("userId") Long userId,
        @Param("from") Instant from,
        @Param("to") Instant to
    );


    // ==========================================
    // TOTAL TRADED VALUE
    // ==========================================

    @Query("""
        SELECT COALESCE(SUM(t.tradeValue), 0)
        FROM PaperTrade t
        WHERE t.userId = :userId
        """)
    BigDecimal calculateTotalTradedValue(
        @Param("userId") Long userId
    );
}