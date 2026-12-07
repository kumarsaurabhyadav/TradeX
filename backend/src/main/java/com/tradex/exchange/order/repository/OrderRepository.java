package com.tradex.exchange.order.repository;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.tradex.exchange.order.model.OrderStatus;
import com.tradex.exchange.order.model.OrderType;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    // Find existing order for idempotency
    Optional<Order> findByUserIdAndClientOrderId(
        Long userId,
        String clientOrderId
    );

    // Get all orders belonging to a trader
    Page<Order> findByUserIdOrderByCreatedAtDescIdDesc(
        Long userId,
        Pageable pageable
    );

    // Get a specific order belonging to a trader
    Optional<Order> findByIdAndUserId(
        Long id,
        Long userId
    );

    List<Order> findByStatusInAndOrderTypeOrderByCreatedAtAscIdAsc(

    List<OrderStatus> statuses,

    OrderType orderType
    );

    // Lock order before modifying its status
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT o FROM Order o
        WHERE o.id = :orderId
        AND o.userId = :userId
    """)
    Optional<Order> findByIdAndUserIdForUpdate(
        @Param("orderId") Long orderId,
        @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
    SELECT o FROM Order o
    WHERE o.id = :orderId
""")
Optional<Order> findByIdForUpdate(
    @Param("orderId") Long orderId
);

List<Order>
findByStockIdAndSideAndStatusInAndOrderTypeOrderByCreatedAtAscIdAsc(

    Long stockId,

    OrderSide side,

    List<OrderStatus> statuses,

    OrderType orderType

);

}