package com.tradex.exchange.trade.service;

import java.util.List;
import java.util.Locale;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.trade.dto.MyTradeResponse;
import com.tradex.exchange.trade.dto.MarketTradeResponse;
import com.tradex.exchange.trade.model.Trade;
import com.tradex.exchange.trade.repository.TradeRepository;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TradeHistoryService {

    private final TradeRepository tradeRepository;

    private final OrderRepository orderRepository;

    private final StockRepository stockRepository;


    public Page<MyTradeResponse> getMyTrades(
        Long userId,
        Pageable pageable
    ) {

        validatePageable(pageable);

        return tradeRepository
            .findByBuyerIdOrSellerIdOrderByExecutedAtDescIdDesc(

                userId,

                userId,

                pageable
            )
            .map(trade ->
                MyTradeResponse.from(trade, userId)
            );
    }


    public MyTradeResponse getTradeById(
        Long userId,
        Long tradeId
    ) {

        Trade trade = tradeRepository
            .findById(tradeId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Trade not found"
                )
            );

        if (
            !trade.getBuyerId().equals(userId) &&
            !trade.getSellerId().equals(userId)
        ) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Trade not found"
            );
        }

        return MyTradeResponse.from(
            trade,
            userId
        );
    }


    public List<MyTradeResponse> getOrderTrades(
        Long userId,
        Long orderId
    ) {

        Order order = orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
                )
            );

        List<Trade> trades;

        if (order.getSide() == OrderSide.BUY) {

            trades = tradeRepository
                .findByBuyOrderIdOrderByExecutedAtAscIdAsc(
                    orderId
                );

        } else {

            trades = tradeRepository
                .findBySellOrderIdOrderByExecutedAtAscIdAsc(
                    orderId
                );
        }

        return trades.stream()
            .map(trade ->
                MyTradeResponse.from(trade, userId)
            )
            .toList();
    }


    public Page<MarketTradeResponse> getMarketTrades(
        String symbol,
        Pageable pageable
    ) {

        validatePageable(pageable);

        String normalizedSymbol =
            symbol.trim()
                .toUpperCase(Locale.ROOT);

        Stock stock = stockRepository
            .findBySymbol(normalizedSymbol)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock not found"
                )
            );

        return tradeRepository
            .findByStockIdOrderByExecutedAtDescIdDesc(
                stock.getId(),
                pageable
            )
            .map(trade ->
                MarketTradeResponse.from(trade)
            );
    }


    private void validatePageable(
        Pageable pageable
    ) {

        if (
            pageable.isUnpaged() ||
            pageable.getPageSize() > 100
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Page size must be between 1 and 100"
            );
        }
    }
}