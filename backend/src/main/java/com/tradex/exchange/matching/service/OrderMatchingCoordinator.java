package com.tradex.exchange.matching.service;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderStatus;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.orderbook.model.BookOrder;

import com.tradex.exchange.matching.model.MatchResult;
import com.tradex.exchange.matching.model.MatchingResult;

import com.tradex.exchange.trade.service.TradeExecutionService;

@Service
@RequiredArgsConstructor
public class OrderMatchingCoordinator {

    private final OrderRepository orderRepository;

    private final OrderMatchingService orderMatchingService;

    private final TradeExecutionService tradeExecutionService;

    private final ExchangeTransactionLock exchangeTransactionLock;


    @Transactional(propagation = Propagation.MANDATORY)
    public MatchingResult matchIncomingOrder(
        Order incomingOrder
    ) {

        exchangeTransactionLock.acquire();

        OrderSide oppositeSide =
            incomingOrder.getSide() == OrderSide.BUY
                ? OrderSide.SELL
                : OrderSide.BUY;

        List<Order> restingOrders =
            orderRepository
                .findByStockIdAndSideAndStatusInAndOrderTypeOrderByCreatedAtAscIdAsc(

                    incomingOrder.getStockId(),

                    oppositeSide,

                    List.of(
                        OrderStatus.OPEN,
                        OrderStatus.PARTIALLY_FILLED
                    ),

                    OrderType.LIMIT
                );

        List<BookOrder> restingBookOrders =
            restingOrders.stream()
                .filter(order ->
                    order.getRemainingQuantity() > 0
                )
                .map(order -> BookOrder.from(order))
                .toList();

        BookOrder incomingBookOrder =
            BookOrder.from(incomingOrder);

        MatchingResult matchingResult =
            orderMatchingService.matchOrder(
                incomingBookOrder,
                restingBookOrders
            );

        for (MatchResult match : matchingResult.matches()) {

            tradeExecutionService.executeTrade(match);
        }

        return matchingResult;
    }
}