package com.tradex.exchange.trade.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.matching.model.MatchResult;

import com.tradex.exchange.order.model.Order;
import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderStatus;
import com.tradex.exchange.order.model.OrderType;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.trade.model.Trade;
import com.tradex.exchange.trade.repository.TradeRepository;
import com.tradex.exchange.trade.dto.TradeExecutionResponse;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.dto.WalletSettlementResponse;
import com.tradex.exchange.wallet.service.WalletService;

import com.tradex.exchange.portfolio.service.PortfolioService;
import com.tradex.exchange.matching.service.ExchangeTransactionLock;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import com.tradex.exchange.realtime.event.ExchangeUpdateEvent;

@Service
@RequiredArgsConstructor
public class TradeExecutionService {

    private final TradeRepository tradeRepository;

    private final OrderRepository orderRepository;

    private final StockRepository stockRepository;

    private final UserRepository userRepository;

    private final WalletService walletService;

    private final PortfolioService portfolioService;

    private final ExchangeTransactionLock exchangeTransactionLock;

    private final ApplicationEventPublisher eventPublisher;

    // ==============================
    // ATOMIC TRADE EXECUTION
    // ==============================

    @Transactional
    public TradeExecutionResponse executeTrade(
            MatchResult match) {
        exchangeTransactionLock.acquire();
        validateMatch(match);

        // 1. Lock users in deterministic order.

        Long firstUserId = Math.min(
                match.buyerId(),
                match.sellerId());

        Long secondUserId = Math.max(
                match.buyerId(),
                match.sellerId());

        lockTrader(firstUserId);

        lockTrader(secondUserId);

        // 2. Lock orders in deterministic order.

        Long firstOrderId = Math.min(
                match.buyOrderId(),
                match.sellOrderId());

        Long secondOrderId = Math.max(
                match.buyOrderId(),
                match.sellOrderId());

        Order firstOrder = lockOrder(firstOrderId);

        Order secondOrder = lockOrder(secondOrderId);

        Order buyOrder = firstOrder.getId().equals(match.buyOrderId())
                ? firstOrder
                : secondOrder;

        Order sellOrder = firstOrder.getId().equals(match.sellOrderId())
                ? firstOrder
                : secondOrder;

        // 3. Validate actual database orders.

        validateOrderDetails(
                match,
                buyOrder,
                sellOrder);

        // 4. Lock stock.

        Stock stock = stockRepository
                .findByIdForUpdate(match.stockId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Stock not found"));

        if (stock.getStatus() != StockStatus.ACTIVE) {

            throw conflict(
                    "Stock is not available for trading");
        }

        // 5. Prevent duplicate execution.

        if (tradeRepository
                .existsByBuyOrderIdAndSellOrderId(
                        buyOrder.getId(),
                        sellOrder.getId())) {

            throw conflict(
                    "Trade already executed for this order pair");
        }

        // 6. Validate execution price and quantity.

        BigDecimal executionPrice = normalizePrice(match.executionPrice());

        long executionQuantity = match.executionQuantity();

        validateExecution(
                buyOrder,
                sellOrder,
                executionPrice,
                executionQuantity);

        BigDecimal tradeValue = executionPrice.multiply(
                BigDecimal.valueOf(executionQuantity));

        if (tradeValue.compareTo(
                match.tradeValue()) != 0) {

            throw conflict(
                    "Trade value does not match execution details");
        }

        // 7. Persist trade record.
        // Still inside the same uncommitted transaction.

        Trade trade = new Trade();

        trade.setStockId(stock.getId());

        trade.setBuyOrderId(buyOrder.getId());

        trade.setSellOrderId(sellOrder.getId());

        trade.setBuyerId(buyOrder.getUserId());

        trade.setSellerId(sellOrder.getUserId());

        trade.setPrice(executionPrice);

        trade.setQuantity(executionQuantity);

        Trade savedTrade = tradeRepository.saveAndFlush(trade);

        // 8. Settle buyer and seller wallets.
        // Wallet settlement also records ledger entries.

        WalletSettlementResponse walletSettlement = walletService.settleTrade(

                buyOrder.getUserId(),

                sellOrder.getUserId(),

                buyOrder.getPrice(),

                executionPrice,

                executionQuantity,

                savedTrade.getId().toString());

        // 9. Transfer shares.

        portfolioService.settleTrade(

                buyOrder.getUserId(),

                sellOrder.getUserId(),

                stock.getId(),

                executionQuantity,

                executionPrice);

        // 10. Update order fill quantities and statuses.

        updateOrderAfterExecution(
                buyOrder,
                executionQuantity);

        updateOrderAfterExecution(
                sellOrder,
                executionQuantity);

        orderRepository.save(buyOrder);

        orderRepository.save(sellOrder);

        // 11. Update market information.

        stock.setCurrentPrice(executionPrice);

        stock.setTotalVolume(
                Math.addExact(
                        stock.getTotalVolume(),
                        executionQuantity));

        stockRepository.save(stock);

        // 12. Flush pending changes.

        orderRepository.flush();

        stockRepository.flush();

        // 13. Publish real-time trade execution event.

        eventPublisher.publishEvent(

                new ExchangeUpdateEvent(

                        stock.getId(),

                        Set.of(

                                buyOrder.getUserId(),

                                sellOrder.getUserId()),

                        Set.of(

                                buyOrder.getId(),

                                sellOrder.getId()),

                        true));

        // 14. Return execution response.

        return new TradeExecutionResponse(

                savedTrade.getId(),

                stock.getId(),

                buyOrder.getId(),

                sellOrder.getId(),

                buyOrder.getUserId(),

                sellOrder.getUserId(),

                executionPrice,

                executionQuantity,

                savedTrade.getTradeValue(),

                walletSettlement.refundAmount(),

                buyOrder.getFilledQuantity(),

                buyOrder.getRemainingQuantity(),

                buyOrder.getStatus(),

                sellOrder.getFilledQuantity(),

                sellOrder.getRemainingQuantity(),

                sellOrder.getStatus(),

                stock.getCurrentPrice(),

                stock.getTotalVolume(),

                savedTrade.getExecutedAt());
    }

    // ==============================
    // VALIDATE MATCH
    // ==============================

    private void validateMatch(MatchResult match) {

        if (match == null) {

            throw badRequest(
                    "Match result is required");
        }

        if (match.stockId() == null ||
                match.buyOrderId() == null ||
                match.sellOrderId() == null ||
                match.buyerId() == null ||
                match.sellerId() == null ||
                match.executionPrice() == null ||
                match.tradeValue() == null) {

            throw badRequest(
                    "Incomplete match result");
        }

        if (match.buyOrderId().equals(
                match.sellOrderId())) {

            throw conflict(
                    "Buy and sell orders must be different");
        }

        if (match.buyerId().equals(
                match.sellerId())) {

            throw conflict(
                    "Self-trading is not allowed");
        }

        if (match.executionQuantity() <= 0) {

            throw badRequest(
                    "Execution quantity must be positive");
        }

        normalizePrice(match.executionPrice());
    }

    // ==============================
    // LOCK TRADER
    // ==============================

    private void lockTrader(Long userId) {

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (user.getRole() != UserRole.TRADER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only traders can execute trades");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {

            throw conflict(
                    "Trader account is not active");
        }
    }

    // ==============================
    // LOCK ORDER
    // ==============================

    private Order lockOrder(Long orderId) {

        return orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"));
    }

    // ==============================
    // VALIDATE ORDER DETAILS
    // ==============================

    private void validateOrderDetails(

            MatchResult match,

            Order buyOrder,

            Order sellOrder

    ) {

        if (buyOrder.getSide() != OrderSide.BUY ||
                sellOrder.getSide() != OrderSide.SELL) {

            throw conflict(
                    "Invalid order sides");
        }

        if (buyOrder.getOrderType() != OrderType.LIMIT ||
                sellOrder.getOrderType() != OrderType.LIMIT) {

            throw conflict(
                    "Only LIMIT orders can be executed");
        }

        if (!buyOrder.getStockId().equals(match.stockId()) ||
                !sellOrder.getStockId().equals(match.stockId())) {

            throw conflict(
                    "Order stock mismatch");
        }

        if (!buyOrder.getUserId().equals(match.buyerId()) ||
                !sellOrder.getUserId().equals(match.sellerId())) {

            throw conflict(
                    "Order ownership mismatch");
        }

        if (!isExecutable(buyOrder) ||
                !isExecutable(sellOrder)) {

            throw conflict(
                    "Order is not executable");
        }
    }

    // ==============================
    // VALIDATE EXECUTION
    // ==============================

    private void validateExecution(

            Order buyOrder,

            Order sellOrder,

            BigDecimal executionPrice,

            long quantity

    ) {

        if (buyOrder.getPrice().compareTo(
                sellOrder.getPrice()) < 0) {

            throw conflict(
                    "Order prices do not cross");
        }

        if (executionPrice.compareTo(
                buyOrder.getPrice()) > 0) {

            throw conflict(
                    "Execution price exceeds buy limit");
        }

        if (executionPrice.compareTo(
                sellOrder.getPrice()) < 0) {

            throw conflict(
                    "Execution price is below sell limit");
        }

        long maximumQuantity = Math.min(
                buyOrder.getRemainingQuantity(),
                sellOrder.getRemainingQuantity());

        if (quantity != maximumQuantity) {

            throw conflict(
                    "Execution quantity does not match remaining orders");
        }
    }

    // ==============================
    // UPDATE ORDER
    // ==============================

    private void updateOrderAfterExecution(

            Order order,

            long quantity

    ) {

        long filledQuantity = Math.addExact(
                order.getFilledQuantity(),
                quantity);

        if (filledQuantity > order.getQuantity()) {

            throw conflict(
                    "Order quantity exceeded");
        }

        order.setFilledQuantity(filledQuantity);

        if (filledQuantity == order.getQuantity().longValue()) {

            order.setStatus(OrderStatus.FILLED);

        } else {

            order.setStatus(
                    OrderStatus.PARTIALLY_FILLED);
        }
    }

    // ==============================
    // CHECK EXECUTABLE STATUS
    // ==============================

    private boolean isExecutable(Order order) {

        return (

        order.getStatus() == OrderStatus.OPEN ||

                order.getStatus() == OrderStatus.PARTIALLY_FILLED

        ) && order.getRemainingQuantity() > 0;
    }

    // ==============================
    // NORMALIZE PRICE
    // ==============================

    private BigDecimal normalizePrice(
            BigDecimal price) {

        if (price == null || price.signum() <= 0) {

            throw badRequest(
                    "Execution price must be positive");
        }

        try {

            BigDecimal normalized = price.setScale(
                    2,
                    RoundingMode.UNNECESSARY);

            if (normalized.precision() > 14) {

                throw badRequest(
                        "Execution price exceeds supported limit");
            }

            return normalized;

        } catch (ArithmeticException exception) {

            throw badRequest(
                    "Invalid execution price precision");
        }
    }

    private ResponseStatusException conflict(
            String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message);
    }

    private ResponseStatusException badRequest(
            String message) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message);
    }
}