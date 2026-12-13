package com.tradex.exchange.admin.service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.tradex.exchange.admin.dto.AdminMarketStatusResponse;
import com.tradex.exchange.marketdata.service.MarketSubscriptionService;
import com.tradex.exchange.marketdata.websocket.AngelOneWebSocketClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminMarketService {

    private final AngelOneWebSocketClient webSocketClient;

    private final MarketSubscriptionService subscriptionService;


    // ==========================================
    // PROVIDER MONITORING
    // ==========================================

    public AdminMarketStatusResponse getMarketStatus() {

        Map<String, Object> connectionStatus =
            new HashMap<>(
                webSocketClient.getStatus()
            );

        Map<String, Object> subscriptionStatus =
            new HashMap<>(
                subscriptionService.getManagedStatus()
            );

        boolean connected = Boolean.TRUE.equals(
            connectionStatus.get("connected")
        );

        boolean running = Boolean.TRUE.equals(
            connectionStatus.get("running")
        );

        return new AdminMarketStatusResponse(

            "ANGEL_ONE",

            connected,

            running,

            connectionStatus,

            subscriptionStatus,

            Instant.now()

        );

    }

}