package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperTrade;
import com.tradex.exchange.papertrading.repository.PaperOrderRepository;
import com.tradex.exchange.papertrading.repository.PaperTradeRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperExecutionService {

    private final PaperOrderRepository orderRepository;

    private final PaperTradeRepository tradeRepository;

    private final StockRepository stockRepository;

    private final PaperWalletSettlementService walletSettlementService;

    private final PaperPortfolioSettlementService portfolioSettlementService;

    private final PaperOrderLifecycleService lifecycleService;

    private final PaperOrderValidationService validationService;

    private final PaperExecutionQuoteValidationService quoteValidationService;

    private final PaperTradingEventPublisher paperTradingEventPublisher;

    private final PaperAccountAccessService accountAccessService;


    // ==========================================
    // EXECUTE PAPER ORDER
    // ==========================================

    @Transactional
    public PaperOrder executeOrder(

        Long orderId,

        PaperExecutionQuote quote

    ) {

        PaperOrder order = orderRepository
            .findByIdForUpdate(orderId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Paper order not found"
                )
            );


        // ==========================================
        // IDEMPOTENT EXECUTION
        // ==========================================

        if (order.getStatus() == PaperOrderStatus.FILLED) {

            if (!tradeRepository.existsByOrderId(orderId)) {

                throw new IllegalStateException(
                    "Filled order has no associated paper trade"
                );
            }

            // Already executed orders must not publish
            // duplicate execution events.

            return order;
        }


        if (order.isTerminal()) {

            throw conflict(
                "Terminal order cannot be executed"
            );
        }


        validateExecutionState(order);

        accountAccessService.requireActiveTraderForUpdate(
            order.getUserId()
        );


        // ==========================================
        // LOAD STOCK INSTRUMENT
        // ==========================================

        Stock stock = stockRepository
            .findById(order.getStockId())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Stock instrument not found"
                )
            );


        // ==========================================
        // LOCK USER WALLET
        // ==========================================

        walletSettlementService.lockWallet(
            order.getUserId()
        );


        // Validate freshness after acquiring the wallet lock.

        Instant executedAt = Instant.now();

        BigDecimal executionPrice =
            quoteValidationService.validateQuote(
                stock,
                quote,
                executedAt
            );


        // ==========================================
        // VALIDATE LIMIT ORDER ELIGIBILITY
        // ==========================================

        if (order.isLimitOrder() &&
            !quoteValidationService.isLimitOrderEligible(
                order,
                executionPrice
            )) {

            throw conflict(
                "Limit order is not eligible for execution"
            );
        }


        // ==========================================
        // PREVENT DUPLICATE TRADE CREATION
        // ==========================================

        if (tradeRepository.existsByOrderId(orderId)) {

            throw new IllegalStateException(
                "Trade already exists for an unfilled order"
            );
        }


        // ==========================================
        // CALCULATE TRADE VALUE
        // ==========================================

        long quantity = order.getQuantity();

        BigDecimal tradeValue =
            validationService.calculateOrderValue(
                executionPrice,
                quantity
            );


        BigDecimal realizedPnl = null;


        // ==========================================
        // FINANCIAL SETTLEMENT
        // ==========================================

        if (order.isBuyOrder()) {

            settleBuy(
                order,
                executionPrice,
                tradeValue
            );

        } else if (order.isSellOrder()) {

            realizedPnl = settleSell(
                order,
                executionPrice,
                tradeValue
            );

        } else {

            throw conflict("Invalid order side");
        }


        // ==========================================
        // CREATE PAPER TRADE
        // ==========================================

        PaperTrade trade = new PaperTrade(

            order.getId(),

            order.getUserId(),

            order.getStockId(),

            order.getSide(),

            executionPrice,

            quantity,

            realizedPnl,

            quote.source(),

            quote.marketTimestamp(),

            executedAt
        );


        tradeRepository.saveAndFlush(trade);


        // ==========================================
        // MARK ORDER AS FILLED
        // ==========================================

        lifecycleService.markFilled(
            order,
            executionPrice
        );


        PaperOrder savedOrder =
            orderRepository.saveAndFlush(order);


        // ==========================================
        // PUBLISH ORDER EXECUTED EVENT
        // ==========================================

        paperTradingEventPublisher.publishOrderExecuted(

            savedOrder.getUserId(),

            savedOrder.getId(),

            savedOrder.getStockId()
        );


        // WebSocket notification will be delivered
        // by the listener after transaction commit.

        return savedOrder;
    }


    // ==========================================
    // BUY ORDER SETTLEMENT
    // ==========================================

    private void settleBuy(

        PaperOrder order,

        BigDecimal executionPrice,

        BigDecimal tradeValue

    ) {

        if (order.isMarketOrder()) {

            walletSettlementService.settleMarketBuy(

                order.getUserId(),

                order.getId(),

                tradeValue
            );

        } else {

            walletSettlementService.settleLimitBuy(

                order.getUserId(),

                order.getId(),

                order.getReservedAmount(),

                tradeValue
            );
        }


        portfolioSettlementService.creditPurchasedShares(

            order.getUserId(),

            order.getStockId(),

            order.getQuantity(),

            executionPrice
        );
    }


    // ==========================================
    // SELL ORDER SETTLEMENT
    // ==========================================

    private BigDecimal settleSell(

        PaperOrder order,

        BigDecimal executionPrice,

        BigDecimal tradeValue

    ) {

        BigDecimal realizedPnl;


        if (order.isMarketOrder()) {

            realizedPnl =
                portfolioSettlementService.settleMarketSell(

                    order.getUserId(),

                    order.getStockId(),

                    order.getQuantity(),

                    executionPrice
                );

        } else {

            if (order.getReservedQuantity() !=
                order.getQuantity()) {

                throw conflict(
                    "Invalid sell order reservation"
                );
            }

            realizedPnl =
                portfolioSettlementService.settleLimitSell(

                    order.getUserId(),

                    order.getStockId(),

                    order.getReservedQuantity(),

                    executionPrice
                );
        }


        walletSettlementService.settleSell(

            order.getUserId(),

            order.getId(),

            tradeValue
        );


        return realizedPnl;
    }


    // ==========================================
    // VALIDATE ORDER EXECUTION STATE
    // ==========================================

    private void validateExecutionState(
        PaperOrder order
    ) {

        if (order.isMarketOrder() &&
            order.getStatus() != PaperOrderStatus.PENDING) {

            throw conflict(
                "Market order must be PENDING"
            );
        }


        if (order.isLimitOrder() &&
            order.getStatus() != PaperOrderStatus.OPEN) {

            throw conflict(
                "Limit order must be OPEN"
            );
        }


        if (!order.isMarketOrder() &&
            !order.isLimitOrder()) {

            throw conflict(
                "Invalid order type"
            );
        }


        if (order.getFilledQuantity() != 0) {

            throw conflict(
                "Partially filled orders are not supported"
            );
        }
    }


    // ==========================================
    // CONFLICT EXCEPTION
    // ==========================================

    private ResponseStatusException conflict(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            message
        );
    }
}