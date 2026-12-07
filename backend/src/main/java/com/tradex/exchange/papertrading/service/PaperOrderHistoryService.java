package com.tradex.exchange.papertrading.service;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperOrderResponse;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaperOrderHistoryService {

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;


    // ==========================================
    // GET USER ORDER HISTORY
    // ==========================================

    public Page<PaperOrderResponse> getMyOrders(

        Long userId,

        PaperOrderStatus status,

        Pageable pageable

    ) {

        Page<PaperOrder> orders;

        if (status == null) {

            orders = orderRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(
                    userId,
                    pageable
                );

        } else {

            orders = orderRepository
                .findByUserIdAndStatusOrderByCreatedAtDescIdDesc(
                    userId,
                    status,
                    pageable
                );
        }

        Map<Long, Stock> stocks = loadStocks(orders);

        return orders.map(order ->
            PaperOrderResponse.from(
                order,
                getSymbol(stocks, order.getStockId())
            )
        );
    }


    // ==========================================
    // GET INDIVIDUAL ORDER
    // ==========================================

    public PaperOrderResponse getOrderById(

        Long userId,

        Long orderId

    ) {

        PaperOrder order = orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Paper order not found"
                )
            );

        Stock stock = stockRepository
            .findById(order.getStockId())
            .orElseThrow(() ->
                new IllegalStateException(
                    "Order instrument not found"
                )
            );

        return PaperOrderResponse.from(
            order,
            stock.getSymbol()
        );
    }


    // ==========================================
    // COUNT OPEN ORDERS
    // ==========================================

    public long countOpenOrders(Long userId) {

        return orderRepository.countByUserIdAndStatus(
            userId,
            PaperOrderStatus.OPEN
        );
    }


    // ==========================================
    // BATCH LOAD INSTRUMENTS
    // ==========================================

    private Map<Long, Stock> loadStocks(
        Page<PaperOrder> orders
    ) {

        var stockIds = orders.getContent()
            .stream()
            .map(PaperOrder::getStockId)
            .distinct()
            .toList();

        return stockRepository.findAllById(stockIds)
            .stream()
            .collect(
                Collectors.toMap(
                    Stock::getId,
                    Function.identity()
                )
            );
    }


    private String getSymbol(

        Map<Long, Stock> stocks,

        Long stockId

    ) {

        Stock stock = stocks.get(stockId);

        if (stock == null) {

            throw new IllegalStateException(
                "Order instrument not found: " + stockId
            );
        }

        return stock.getSymbol();
    }
}