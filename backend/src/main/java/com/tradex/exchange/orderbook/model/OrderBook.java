package com.tradex.exchange.orderbook.model;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.tradex.exchange.order.model.OrderSide;

import com.tradex.exchange.orderbook.dto.OrderBookResponse;
import com.tradex.exchange.orderbook.dto.PriceLevelResponse;

public class OrderBook {

    private final Long stockId;

    // Highest BUY price first
    private final NavigableMap<BigDecimal, PriceLevel> bids;

    // Lowest SELL price first
    private final NavigableMap<BigDecimal, PriceLevel> asks;

    // Fast order lookup
    private final Map<Long, BookOrder> orderIndex;

    private final ReentrantReadWriteLock lock;

    private int totalBuyOrders;

    private int totalSellOrders;

    public OrderBook(Long stockId) {

        this.stockId = stockId;

        this.bids = new TreeMap<>(
            Comparator.reverseOrder()
        );

        this.asks = new TreeMap<>();

        this.orderIndex = new HashMap<>();

        this.lock = new ReentrantReadWriteLock();
    }

    // Add order to order book
    public void addOrder(BookOrder order) {

        lock.writeLock().lock();

        try {

            if (!stockId.equals(order.stockId())) {

                throw new IllegalArgumentException(
                    "Order belongs to another stock"
                );
            }

            if (order.price() == null ||
                order.price().signum() <= 0 ||
                order.remainingQuantity() <= 0) {

                throw new IllegalArgumentException(
                    "Invalid book order"
                );
            }

            if (orderIndex.containsKey(order.orderId())) {
                return;
            }

            NavigableMap<BigDecimal, PriceLevel> bookSide =
                order.side() == OrderSide.BUY

                    ? bids

                    : asks;

            PriceLevel priceLevel =
                bookSide.computeIfAbsent(

                    order.price(),

                    PriceLevel::new
                );

            priceLevel.addOrder(order);

            orderIndex.put(
                order.orderId(),
                order
            );

            if (order.side() == OrderSide.BUY) {

                totalBuyOrders++;

            } else {

                totalSellOrders++;
            }

        } finally {

            lock.writeLock().unlock();
        }
    }

    // Remove cancelled order
    public boolean removeOrder(Long orderId) {

        lock.writeLock().lock();

        try {

            BookOrder order = orderIndex.get(orderId);

            if (order == null) {
                return false;
            }

            NavigableMap<BigDecimal, PriceLevel> bookSide =
                order.side() == OrderSide.BUY

                    ? bids

                    : asks;

            PriceLevel priceLevel =
                bookSide.get(order.price());

            priceLevel.removeOrder(orderId);

            if (priceLevel.isEmpty()) {

                bookSide.remove(order.price());
            }

            orderIndex.remove(orderId);

            if (order.side() == OrderSide.BUY) {

                totalBuyOrders--;

            } else {

                totalSellOrders--;
            }

            return true;

        } finally {

            lock.writeLock().unlock();
        }
    }

    // Highest BUY price
    public BigDecimal getBestBid() {

        lock.readLock().lock();

        try {

            return bids.isEmpty()

                ? null

                : bids.firstKey();

        } finally {

            lock.readLock().unlock();
        }
    }

    // Lowest SELL price
    public BigDecimal getBestAsk() {

        lock.readLock().lock();

        try {

            return asks.isEmpty()

                ? null

                : asks.firstKey();

        } finally {

            lock.readLock().unlock();
        }
    }

    // First BUY order according to price-time priority
    public BookOrder getBestBuyOrder() {

        lock.readLock().lock();

        try {

            return bids.isEmpty()

                ? null

                : bids.firstEntry()
                    .getValue()
                    .getFirstOrder();

        } finally {

            lock.readLock().unlock();
        }
    }

    // First SELL order according to price-time priority
    public BookOrder getBestSellOrder() {

        lock.readLock().lock();

        try {

            return asks.isEmpty()

                ? null

                : asks.firstEntry()
                    .getValue()
                    .getFirstOrder();

        } finally {

            lock.readLock().unlock();
        }
    }

    // Generate consistent market depth snapshot
    public OrderBookResponse snapshot(

        String symbol,

        int depth

    ) {

        lock.readLock().lock();

        try {

            BigDecimal bestBid = bids.isEmpty()

                ? null

                : bids.firstKey();

            BigDecimal bestAsk = asks.isEmpty()

                ? null

                : asks.firstKey();

            BigDecimal spread =

                bestBid != null && bestAsk != null

                    ? bestAsk.subtract(bestBid)

                    : null;

            List<PriceLevelResponse> bidLevels =
                bids.values()
                    .stream()
                    .limit(depth)
                    .map(this::toResponse)
                    .toList();

            List<PriceLevelResponse> askLevels =
                asks.values()
                    .stream()
                    .limit(depth)
                    .map(this::toResponse)
                    .toList();

            return new OrderBookResponse(

                stockId,

                symbol,

                bestBid,

                bestAsk,

                spread,

                totalBuyOrders,

                totalSellOrders,

                bidLevels,

                askLevels,

                Instant.now()
            );

        } finally {

            lock.readLock().unlock();
        }
    }

    private PriceLevelResponse toResponse(
        PriceLevel level
    ) {

        return new PriceLevelResponse(

            level.getPrice(),

            level.getTotalQuantity(),

            level.getOrderCount()
        );
    }
}