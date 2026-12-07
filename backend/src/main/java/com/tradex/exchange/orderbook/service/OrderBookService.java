package com.tradex.exchange.orderbook.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderStatus;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.orderbook.dto.OrderBookResponse;
import com.tradex.exchange.orderbook.model.BookOrder;
import com.tradex.exchange.orderbook.model.OrderBook;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class OrderBookService {

    private final OrderRepository orderRepository;

    private final StockRepository stockRepository;

    private volatile Map<Long, OrderBook> orderBooks =
        new ConcurrentHashMap<>();

    public OrderBookService(

        OrderRepository orderRepository,

        StockRepository stockRepository

    ) {

        this.orderRepository = orderRepository;

        this.stockRepository = stockRepository;
    }

    // Recover order books on application startup
    @EventListener(ApplicationReadyEvent.class)
    public void recoverOrderBooks() {

        rebuildOrderBooks();

        log.info(
            "Order book recovery completed. Active books: {}",
            orderBooks.size()
        );
    }

    // Rebuild from committed database orders
    private synchronized Map<Long, OrderBook> rebuildOrderBooks() {

        List<Order> pendingOrders =
            orderRepository
                .findByStatusInAndOrderTypeOrderByCreatedAtAscIdAsc(

                    List.of(

                        OrderStatus.OPEN,

                        OrderStatus.PARTIALLY_FILLED
                    ),

                    OrderType.LIMIT
                );

        Map<Long, OrderBook> rebuiltBooks =
            new ConcurrentHashMap<>();

        for (Order order : pendingOrders) {

            if (order.getRemainingQuantity() <= 0) {
                continue;
            }

            OrderBook orderBook =
                rebuiltBooks.computeIfAbsent(

                    order.getStockId(),

                    OrderBook::new
                );

            orderBook.addOrder(
                BookOrder.from(order)
            );
        }

        orderBooks = rebuiltBooks;

        return rebuiltBooks;
    }

    // Get stock market depth
    @Transactional(readOnly = true)
    public OrderBookResponse getOrderBook(

        String symbol,

        int depth

    ) {

        if (depth < 1 || depth > 100) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Depth must be between 1 and 100"
            );
        }

        String normalizedSymbol =
            symbol.trim().toUpperCase(Locale.ROOT);

        Stock stock = stockRepository
            .findBySymbol(normalizedSymbol)
            .orElseThrow(() ->
                new ResponseStatusException(

                    HttpStatus.NOT_FOUND,

                    "Stock not found"
                )
            );

        Map<Long, OrderBook> currentBooks =
            rebuildOrderBooks();

        OrderBook orderBook =
            currentBooks.computeIfAbsent(

                stock.getId(),

                OrderBook::new
            );

        return orderBook.snapshot(

            stock.getSymbol(),

            depth
        );
    }
}