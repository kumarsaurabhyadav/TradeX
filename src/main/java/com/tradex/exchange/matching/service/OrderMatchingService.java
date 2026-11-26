package com.tradex.exchange.matching.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.tradex.exchange.matching.model.MatchResult;
import com.tradex.exchange.matching.model.MatchingResult;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.orderbook.model.BookOrder;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderMatchingService {

    private final MatchingEngine matchingEngine;


    // ==============================
    // MATCH INCOMING ORDER
    // ==============================

    public MatchingResult matchOrder(

        BookOrder incomingOrder,

        List<BookOrder> restingOrders

    ) {

        Objects.requireNonNull(
            incomingOrder,
            "Incoming order cannot be null"
        );

        Objects.requireNonNull(
            restingOrders,
            "Resting orders cannot be null"
        );

        if (incomingOrder.remainingQuantity() <= 0) {

            throw new IllegalArgumentException(
                "Incoming order quantity must be positive"
            );
        }

        List<MatchResult> matches = new ArrayList<>();

        Set<Long> processedOrderIds = new HashSet<>();

        long requestedQuantity =
            incomingOrder.remainingQuantity();

        long remainingQuantity =
            requestedQuantity;

        BigDecimal totalTradeValue =
            BigDecimal.ZERO;


        // Apply price-time priority

        List<BookOrder> sortedOrders = restingOrders
            .stream()
            .filter(Objects::nonNull)

            .filter(order ->
                order.stockId().equals(
                    incomingOrder.stockId()
                )
            )

            .filter(order ->
                order.side() != incomingOrder.side()
            )

            .filter(order ->
                order.remainingQuantity() > 0
            )

            .filter(order ->
                !order.orderId().equals(
                    incomingOrder.orderId()
                )
            )

            .sorted(
                getPriceTimeComparator(
                    incomingOrder.side()
                )
            )

            .toList();


        // Execute matching loop

        for (BookOrder restingOrder : sortedOrders) {

            if (remainingQuantity == 0) {

                break;
            }


            // Prevent duplicate processing

            if (!processedOrderIds.add(
                    restingOrder.orderId())) {

                continue;
            }


            // Stop when prices no longer cross

            if (!isPriceCompatible(
                    incomingOrder,
                    restingOrder)) {

                break;
            }


            // Self-trade prevention
            // Stop at the self-owned resting order

            if (incomingOrder.userId().equals(
                    restingOrder.userId())) {

                break;
            }


            // Create updated incoming order snapshot

            BookOrder updatedIncomingOrder =
                new BookOrder(

                    incomingOrder.orderId(),

                    incomingOrder.userId(),

                    incomingOrder.stockId(),

                    incomingOrder.side(),

                    incomingOrder.price(),

                    remainingQuantity,

                    incomingOrder.createdAt()
                );


            // Reuse existing pairwise matching engine

            Optional<MatchResult> match =
                matchingEngine.match(
                    updatedIncomingOrder,
                    restingOrder
                );


            if (match.isEmpty()) {

                continue;
            }


            MatchResult result = match.orElseThrow();


            // Store proposed execution

            matches.add(result);


            // Update remaining quantity

            remainingQuantity -=
                result.executionQuantity();


            // Update total trade value

            totalTradeValue =
                totalTradeValue.add(
                    result.tradeValue()
                );
        }


        long executedQuantity =
            requestedQuantity - remainingQuantity;


        return new MatchingResult(

            incomingOrder.orderId(),

            requestedQuantity,

            executedQuantity,

            remainingQuantity,

            totalTradeValue,

            matches
        );
    }


    // ==============================
    // PRICE-TIME PRIORITY
    // ==============================

    private Comparator<BookOrder> getPriceTimeComparator(
    OrderSide incomingSide
) {

    Comparator<BookOrder> priceComparator =
        Comparator.comparing(
            (BookOrder order) -> order.price()
        );

    if (incomingSide == OrderSide.SELL) {

        priceComparator =
            priceComparator.reversed();
    }

    return priceComparator
        .thenComparing(order -> order.createdAt())
        .thenComparing(order -> order.orderId());
}


    // ==============================
    // PRICE COMPATIBILITY
    // ==============================

    private boolean isPriceCompatible(

        BookOrder incomingOrder,

        BookOrder restingOrder

    ) {

        if (incomingOrder.side() == OrderSide.BUY) {

            return incomingOrder.price().compareTo(
                restingOrder.price()
            ) >= 0;
        }


        return restingOrder.price().compareTo(
            incomingOrder.price()
        ) >= 0;
    }
}