package com.tradex.exchange.trade.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.trade.model.Trade;

@Repository
public interface TradeRepository
        extends JpaRepository<Trade, Long> {

    Page<Trade> findByStockIdOrderByExecutedAtDescIdDesc(
        Long stockId,
        Pageable pageable
    );

    Page<Trade> findByBuyerIdOrSellerIdOrderByExecutedAtDescIdDesc(
        Long buyerId,
        Long sellerId,
        Pageable pageable
    );

    List<Trade> findByBuyOrderIdOrderByExecutedAtAscIdAsc(
        Long buyOrderId
    );

    List<Trade> findBySellOrderIdOrderByExecutedAtAscIdAsc(
        Long sellOrderId
    );

    boolean existsByBuyOrderIdAndSellOrderId(
    Long buyOrderId,
    Long sellOrderId
    );
}