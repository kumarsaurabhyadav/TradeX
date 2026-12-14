package com.tradex.exchange.realtime.service;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.tradex.exchange.realtime.event.ExchangeUpdateEvent;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.order.dto.OrderResponse;
import com.tradex.exchange.order.repository.OrderRepository;

import com.tradex.exchange.wallet.service.WalletService;
import com.tradex.exchange.portfolio.service.PortfolioService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExchangeEventListener {

    private final RealtimePublisher realtimePublisher;

    private final StockRepository stockRepository;

    private final UserRepository userRepository;

    private final OrderRepository orderRepository;

    private final WalletService walletService;

    private final PortfolioService portfolioService;


    // ==============================
    // HANDLE EXCHANGE EVENT
    // ==============================

    @Async("realtimeExecutor")
    @TransactionalEventListener(
        phase = TransactionPhase.AFTER_COMMIT
    )
    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        readOnly = true
    )
    public void handleExchangeUpdate(
        ExchangeUpdateEvent event
    ) {

        try {

            Stock stock = stockRepository
                .findById(event.stockId())
                .orElseThrow();

            publishMarketUpdates(stock, event);

            publishOrderUpdates(event);

            publishTraderUpdates(event);

        } catch (RuntimeException exception) {

            log.error(
                "Failed to publish exchange update for stock {}",
                event.stockId(),
                exception
            );
        }
    }


    // ==============================
    // PUBLIC MARKET UPDATES
    // ==============================

    private void publishMarketUpdates(

        Stock stock,

        ExchangeUpdateEvent event

    ) {

        String symbol = stock.getSymbol();

        realtimePublisher.publishOrderBook(

            symbol,

            Map.of(

                "stockId", stock.getId(),

                "symbol", symbol,

                "refreshRequired", true
            )
        );

        if (event.tradeExecuted()) {

            realtimePublisher.publishStockPrice(

                symbol,

                Map.of(

                    "stockId", stock.getId(),

                    "symbol", symbol,

                    "currentPrice", stock.getCurrentPrice()
                )
            );

            realtimePublisher.publishTrade(

                symbol,

                Map.of(

                    "stockId", stock.getId(),

                    "symbol", symbol,

                    "refreshRequired", true
                )
            );
        }
    }


    // ==============================
    // PRIVATE ORDER UPDATES
    // ==============================

    private void publishOrderUpdates(
        ExchangeUpdateEvent event
    ) {

        orderRepository
            .findAllById(event.affectedOrderIds())
            .forEach(order -> {

                userRepository
                    .findById(order.getUserId())
                    .filter(this::isActiveTrader)
                    .ifPresent(user ->
                        realtimePublisher.publishOrderUpdate(
                            user.getEmail(),
                            OrderResponse.from(order)
                        )
                    );
            });
    }


    // ==============================
    // PRIVATE WALLET AND PORTFOLIO
    // ==============================

    private void publishTraderUpdates(
        ExchangeUpdateEvent event
    ) {

        for (Long userId : event.affectedUserIds()) {

            User user = userRepository
                .findById(userId)
                .orElse(null);

            if (user == null) {

                continue;
            }

            if (!isActiveTrader(user)) {

                continue;
            }

            realtimePublisher.publishWalletUpdate(

                user.getEmail(),

                walletService.getWallet(userId)
            );

            realtimePublisher.publishPortfolioUpdate(

                user.getEmail(),

                portfolioService.getPortfolio(userId)
            );
        }
    }


    private boolean isActiveTrader(User user) {

        return user.getStatus() == UserStatus.ACTIVE;

    }
}