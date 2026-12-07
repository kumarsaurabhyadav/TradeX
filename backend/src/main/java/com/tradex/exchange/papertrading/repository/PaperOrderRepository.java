package com.tradex.exchange.papertrading.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface PaperOrderRepository
        extends JpaRepository<PaperOrder, Long> {

    // ==========================================
    // ORDER OWNERSHIP
    // ==========================================

    Optional<PaperOrder> findByIdAndUserId(
        Long id,
        Long userId
    );


    // ==========================================
    // IDEMPOTENCY
    // ==========================================

    Optional<PaperOrder> findByUserIdAndClientOrderId(
        Long userId,
        String clientOrderId
    );

    boolean existsByUserIdAndClientOrderId(
        Long userId,
        String clientOrderId
    );


    // ==========================================
    // USER ORDER HISTORY
    // ==========================================

    Page<PaperOrder> findByUserIdOrderByCreatedAtDescIdDesc(
        Long userId,
        Pageable pageable
    );

    Page<PaperOrder> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(
        Long userId,
        PaperOrderStatus status,
        Pageable pageable
    );

    Page<PaperOrder> findByUserIdAndStockIdOrderByCreatedAtDescIdDesc(
        Long userId,
        Long stockId,
        Pageable pageable
    );


    // ==========================================
    // ORDER STATUS
    // ==========================================

    long countByUserIdAndStatus(
        Long userId,
        PaperOrderStatus status
    );


    // ==========================================
    // PESSIMISTIC WRITE LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM PaperOrder o
        WHERE o.id = :orderId
        """)
    Optional<PaperOrder> findByIdForUpdate(
        @Param("orderId") Long orderId
    );


    // ==========================================
    // OWNERSHIP WITH WRITE LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o
        FROM PaperOrder o
        WHERE o.id = :orderId
          AND o.userId = :userId
        """)
    Optional<PaperOrder> findByIdAndUserIdForUpdate(
        @Param("orderId") Long orderId,
        @Param("userId") Long userId
    );


    // ==========================================
    // ELIGIBLE BUY LIMIT ORDERS
    // ==========================================

    @Query("""
        SELECT o.id
        FROM PaperOrder o
        WHERE o.stockId = :stockId
          AND o.status = 'OPEN'
          AND o.side = 'BUY'
          AND o.orderType = 'LIMIT'
          AND o.limitPrice >= :marketPrice
        ORDER BY
            o.limitPrice DESC,
            o.createdAt ASC,
            o.id ASC
        """)
    List<Long> findEligibleBuyOrderIds(
        @Param("stockId") Long stockId,
        @Param("marketPrice") BigDecimal marketPrice,
        Pageable pageable
    );


    // ==========================================
    // ELIGIBLE SELL LIMIT ORDERS
    // ==========================================

    @Query("""
        SELECT o.id
        FROM PaperOrder o
        WHERE o.stockId = :stockId
          AND o.status = 'OPEN'
          AND o.side = 'SELL'
          AND o.orderType = 'LIMIT'
          AND o.limitPrice <= :marketPrice
        ORDER BY
            o.limitPrice ASC,
            o.createdAt ASC,
            o.id ASC
        """)
    List<Long> findEligibleSellOrderIds(
        @Param("stockId") Long stockId,
        @Param("marketPrice") BigDecimal marketPrice,
        Pageable pageable
    );


    // ==========================================
    // STOCKS WITH ACTIVE LIMIT ORDERS
    // ==========================================

    @Query("""
        SELECT DISTINCT o.stockId
        FROM PaperOrder o
        WHERE o.status = 'OPEN'
          AND o.orderType = 'LIMIT'
        ORDER BY o.stockId ASC
        """)
    List<Long> findStockIdsWithOpenLimitOrders();


    // ==========================================
    // PENDING ORDER RECOVERY
    // ==========================================

    @Query("""
        SELECT o.id
        FROM PaperOrder o
        WHERE o.status = 'PENDING'
        ORDER BY o.createdAt ASC, o.id ASC
        """)
    List<Long> findPendingOrderIds(
        Pageable pageable
    );
}