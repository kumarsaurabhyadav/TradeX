package com.tradex.exchange.orderbook.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;

public class PriceLevel {

    private final BigDecimal price;

    private final LinkedHashMap<Long, BookOrder> orders;

    private long totalQuantity;

    public PriceLevel(BigDecimal price) {

        this.price = price;

        this.orders = new LinkedHashMap<>();

        this.totalQuantity = 0;
    }

    public void addOrder(BookOrder order) {

        if (orders.containsKey(order.orderId())) {
            return;
        }

        long newQuantity = Math.addExact(

            totalQuantity,

            order.remainingQuantity()
        );

        orders.put(order.orderId(), order);

        totalQuantity = newQuantity;
    }

    public BookOrder removeOrder(Long orderId) {

        BookOrder removed = orders.remove(orderId);

        if (removed != null) {

            totalQuantity -= removed.remainingQuantity();
        }

        return removed;
    }

    public BookOrder getFirstOrder() {

        return orders.isEmpty()

            ? null

            : orders.firstEntry().getValue();
    }

    public BigDecimal getPrice() {

        return price;
    }

    public long getTotalQuantity() {

        return totalQuantity;
    }

    public int getOrderCount() {

        return orders.size();
    }

    public boolean isEmpty() {

        return orders.isEmpty();
    }
}