package com.tradex.exchange.realtime.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.tradex.exchange.realtime.dto.RealtimeMessage;
import com.tradex.exchange.realtime.model.RealtimeEventType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;


    // ==============================
    // PUBLIC MARKET EVENTS
    // ==============================

    public void publishStockPrice(

        String symbol,

        Object data

    ) {

        publishMarket(

            symbol,

            "price",

            RealtimeEventType.STOCK_PRICE_UPDATED,

            data
        );
    }


    public void publishOrderBook(

        String symbol,

        Object data

    ) {

        publishMarket(

            symbol,

            "orderbook",

            RealtimeEventType.ORDER_BOOK_UPDATED,

            data
        );
    }


    public void publishTrade(

        String symbol,

        Object data

    ) {

        publishMarket(

            symbol,

            "trades",

            RealtimeEventType.TRADE_EXECUTED,

            data
        );
    }


    // ==============================
    // PRIVATE TRADER EVENTS
    // ==============================

    public void publishOrderUpdate(

        String email,

        Object data

    ) {

        publishPrivate(

            email,

            "/queue/orders",

            RealtimeEventType.ORDER_UPDATED,

            data
        );
    }


    public void publishWalletUpdate(

        String email,

        Object data

    ) {

        publishPrivate(

            email,

            "/queue/wallet",

            RealtimeEventType.WALLET_UPDATED,

            data
        );
    }


    public void publishPortfolioUpdate(

        String email,

        Object data

    ) {

        publishPrivate(

            email,

            "/queue/portfolio",

            RealtimeEventType.PORTFOLIO_UPDATED,

            data
        );
    }


    // ==============================
    // HELPER METHODS
    // ==============================

    private void publishMarket(

        String symbol,

        String channel,

        RealtimeEventType eventType,

        Object data

    ) {

        String destination =
            "/topic/market/" + symbol + "/" + channel;

        messagingTemplate.convertAndSend(

            destination,

            RealtimeMessage.of(eventType, data)
        );
    }


    private void publishPrivate(

        String email,

        String destination,

        RealtimeEventType eventType,

        Object data

    ) {

        messagingTemplate.convertAndSendToUser(

            email,

            destination,

            RealtimeMessage.of(eventType, data)
        );
    }
}