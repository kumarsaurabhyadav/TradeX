package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaperLimitOrderScanner {

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;


    public List<Stock> findActiveInstruments() {

        List<Long> stockIds =
            orderRepository.findStockIdsWithOpenLimitOrders();

        if (stockIds.isEmpty()) {

            return List.of();
        }

        return stockRepository.findAllById(stockIds)
            .stream()
            .filter(Stock::isMarketInstrument)
            .filter(stock ->
                stock.getStatus() == StockStatus.ACTIVE
            )
            .sorted(
                Comparator.comparing(Stock::getId)
            )
            .toList();
    }


    public List<Long> findEligibleOrderIds(

        Long stockId,

        BigDecimal marketPrice

    ) {

        PageRequest page = PageRequest.of(
            0,
            PaperTradingConfig.EXECUTION_BATCH_SIZE
        );

        List<Long> buyOrders =
            orderRepository.findEligibleBuyOrderIds(
                stockId,
                marketPrice,
                page
            );

        List<Long> sellOrders =
            orderRepository.findEligibleSellOrderIds(
                stockId,
                marketPrice,
                page
            );

        List<Long> eligibleOrders = new ArrayList<>();

        eligibleOrders.addAll(buyOrders);

        eligibleOrders.addAll(sellOrders);

        return List.copyOf(eligibleOrders);
    }
}