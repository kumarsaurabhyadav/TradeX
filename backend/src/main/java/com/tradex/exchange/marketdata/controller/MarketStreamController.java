package com.tradex.exchange.marketdata.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.marketdata.model.MarketTick;
import com.tradex.exchange.marketdata.service.InstrumentService;
import com.tradex.exchange.marketdata.service.MarketDataCache;
import com.tradex.exchange.marketdata.service.MarketSubscriptionService;
import com.tradex.exchange.marketdata.websocket.AngelOneWebSocketClient;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/marketdata/stream")
@RequiredArgsConstructor
public class MarketStreamController {

    private final AngelOneWebSocketClient webSocketClient;

    private final InstrumentService instrumentService;

    private final MarketDataCache marketDataCache;

    private final MarketSubscriptionService marketSubscriptionService;

    @PostMapping("/connect")
    public Map<String, Object> connect() {

        webSocketClient.connect();

        return webSocketClient.getStatus();
    }

    @PostMapping("/disconnect")
    public Map<String, Object> disconnect() {

    marketSubscriptionService.disconnect();

    return webSocketClient.getStatus();
}

    @PostMapping("/subscribe/{symbol}")
    public Map<String, Object> subscribe(
            @PathVariable String symbol
    ) {

        InstrumentMaster instrument
                = instrumentService.resolve(symbol);

        webSocketClient.subscribe(instrument.token());

        return Map.of(
                "subscriptionRequested", true,
                "symbol", instrument.symbol(),
                "token", instrument.token()
        );
    }

    @PostMapping("/ensure/{symbol}")
    public Map<String, Object> ensureSubscription(
            @PathVariable String symbol
    ) {

        InstrumentMaster instrument
                = instrumentService.resolve(symbol);

        marketSubscriptionService.ensureSubscription(
                instrument.token()
        );

        return Map.of(
                "subscriptionRequested", true,
                "symbol", instrument.symbol(),
                "token", instrument.token()
        );
    }

    @PostMapping("/unsubscribe/{symbol}")
public Map<String, Object> unsubscribe(
        @PathVariable String symbol
) {

    InstrumentMaster instrument =
            instrumentService.resolve(symbol);

    marketSubscriptionService.removeSubscription(
            instrument.token()
    );

    return Map.of(
            "unsubscriptionRequested", true,
            "symbol", instrument.symbol()
    );
}

    @GetMapping("/status")
public Map<String, Object> getStatus() {

    Map<String, Object> status =
            new java.util.HashMap<>(
                    webSocketClient.getStatus()
            );

    status.put(
            "subscriptionManagement",
            marketSubscriptionService.getManagedStatus()
    );

    return status;
}

    @GetMapping("/tick/{symbol}")
    public MarketTick getLatestTick(
            @PathVariable String symbol
    ) {

        InstrumentMaster instrument
                = instrumentService.resolve(symbol);

        return marketDataCache.get(
                instrument.exchange(),
                instrument.token()
        ).orElseThrow(()
                -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No market tick received for " + symbol
                )
        );
    }

    @GetMapping("/ticks")
    public Map<String, MarketTick> getAllTicks() {

        return marketDataCache.getAll();
    }
}
