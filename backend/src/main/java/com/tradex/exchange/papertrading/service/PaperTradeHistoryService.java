package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperTradeResponse;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperTrade;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.papertrading.repository.PaperTradeRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaperTradeHistoryService {

    private final PaperTradeRepository tradeRepository;

    private final PaperOrderRepository orderRepository;

    private final StockRepository stockRepository;


    // ==========================================
    // GET USER TRADE HISTORY
    // ==========================================

    public Page<PaperTradeResponse> getMyTrades(

        Long userId,

        PaperOrderSide side,

        Pageable pageable

    ) {

        Page<PaperTrade> trades;

        if (side == null) {

            trades = tradeRepository
                .findByUserIdOrderByExecutedAtDescIdDesc(
                    userId,
                    pageable
                );

        } else {

            trades = tradeRepository
                .findByUserIdAndSideOrderByExecutedAtDescIdDesc(
                    userId,
                    side,
                    pageable
                );
        }

        Map<Long, Stock> stocks = loadStocks(trades);

        return trades.map(trade ->
            PaperTradeResponse.from(
                trade,
                getSymbol(stocks, trade.getStockId())
            )
        );
    }


    // ==========================================
    // GET INDIVIDUAL TRADE
    // ==========================================

    public PaperTradeResponse getTradeById(

        Long userId,

        Long tradeId

    ) {

        PaperTrade trade = tradeRepository
            .findByIdAndUserId(tradeId, userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Paper trade not found"
                )
            );

        return toResponse(trade);
    }


    // ==========================================
    // GET TRADE ASSOCIATED WITH ORDER
    // ==========================================

    public PaperTradeResponse getTradeByOrderId(

        Long userId,

        Long orderId

    ) {

        orderRepository
            .findByIdAndUserId(orderId, userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Paper order not found"
                )
            );

        PaperTrade trade = tradeRepository
            .findByOrderId(orderId)
            .filter(result ->
                userId.equals(result.getUserId())
            )
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Executed trade not found for order"
                )
            );

        return toResponse(trade);
    }


    // ==========================================
    // REALIZED P&L
    // ==========================================

    public BigDecimal getTotalRealizedPnl(Long userId) {

        BigDecimal pnl =
            tradeRepository.calculateTotalRealizedPnl(
                userId
            );

        return pnl == null
            ? BigDecimal.ZERO.setScale(2)
            : pnl;
    }


    // ==========================================
    // TOTAL TRADE COUNT
    // ==========================================

    public long getTotalTradeCount(Long userId) {

        return tradeRepository.countByUserId(userId);
    }


    // ==========================================
    // TOTAL TRADED VALUE
    // ==========================================

    public BigDecimal getTotalTradedValue(Long userId) {

        BigDecimal value =
            tradeRepository.calculateTotalTradedValue(
                userId
            );

        return value == null
            ? BigDecimal.ZERO.setScale(2)
            : value;
    }


    private PaperTradeResponse toResponse(
        PaperTrade trade
    ) {

        Stock stock = stockRepository
            .findById(trade.getStockId())
            .orElseThrow(() ->
                new IllegalStateException(
                    "Trade instrument not found"
                )
            );

        return PaperTradeResponse.from(
            trade,
            stock.getSymbol()
        );
    }


    private Map<Long, Stock> loadStocks(
        Page<PaperTrade> trades
    ) {

        var stockIds = trades.getContent()
            .stream()
            .map(PaperTrade::getStockId)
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
                "Trade instrument not found: " + stockId
            );
        }

        return stock.getSymbol();
    }
}