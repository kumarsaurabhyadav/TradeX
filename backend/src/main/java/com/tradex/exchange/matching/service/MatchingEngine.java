package com.tradex.exchange.matching.service;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.tradex.exchange.matching.model.MatchResult;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.orderbook.model.BookOrder;

@Service
public class MatchingEngine {

    public Optional<MatchResult> match(
        BookOrder incomingOrder,
        BookOrder restingOrder
    ) {

        // Validate orders
        if (incomingOrder == null || restingOrder == null) {
            return Optional.empty();
        }

        // Prevent matching the same order
        if (incomingOrder.orderId().equals(
                restingOrder.orderId())) {

            return Optional.empty();
        }

        // Both orders must belong to the same stock
        if (!incomingOrder.stockId().equals(
                restingOrder.stockId())) {

            return Optional.empty();
        }

        // Prevent self-trading
        if (incomingOrder.userId().equals(
                restingOrder.userId())) {

            return Optional.empty();
        }

        // Orders must have opposite sides
        if (incomingOrder.side() == restingOrder.side()) {

            return Optional.empty();
        }

        // Validate remaining quantities
        if (incomingOrder.remainingQuantity() <= 0 ||
            restingOrder.remainingQuantity() <= 0) {

            return Optional.empty();
        }

        BookOrder buyOrder;

        BookOrder sellOrder;

        if (incomingOrder.side() == OrderSide.BUY) {

            buyOrder = incomingOrder;

            sellOrder = restingOrder;

        } else {

            buyOrder = restingOrder;

            sellOrder = incomingOrder;
        }

        // Check price compatibility
        if (buyOrder.price().compareTo(
                sellOrder.price()) < 0) {

            return Optional.empty();
        }

        // Calculate execution quantity
        long executionQuantity = Math.min(

            buyOrder.remainingQuantity(),

            sellOrder.remainingQuantity()
        );

        // Trade executes at resting order price
        BigDecimal executionPrice = restingOrder.price();

        // Calculate total trade value
        BigDecimal tradeValue = executionPrice.multiply(

            BigDecimal.valueOf(executionQuantity)
        );

        return Optional.of(

            new MatchResult(

                buyOrder.stockId(),

                buyOrder.orderId(),

                sellOrder.orderId(),

                buyOrder.userId(),

                sellOrder.userId(),

                executionPrice,

                executionQuantity,

                tradeValue
            )
        );
    }
}