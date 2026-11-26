package com.tradex.exchange.portfolio.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tradex.exchange.portfolio.model.Holding;

public interface HoldingRepository
        extends JpaRepository<Holding, Long> {

    List<Holding> findAllByUserIdOrderByIdAsc(
        Long userId
    );

    Optional<Holding> findByUserIdAndStockId(
        Long userId,
        Long stockId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT h FROM Holding h
        WHERE h.userId = :userId
        AND h.stockId = :stockId
    """)
    Optional<Holding> findForUpdate(

        @Param("userId") Long userId,

        @Param("stockId") Long stockId
    );
}