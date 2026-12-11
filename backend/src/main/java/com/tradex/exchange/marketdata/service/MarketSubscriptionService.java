package com.tradex.exchange.marketdata.service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.websocket.AngelOneWebSocketClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketSubscriptionService {

    private final AngelOneWebSocketClient webSocketClient;

    private static final Duration SUBSCRIPTION_TTL =
            Duration.ofMinutes(3);

    private static final int MAX_MANAGED_SUBSCRIPTIONS = 80;

    private final Map<String, Instant> activeSubscriptions =
            new HashMap<>();

    public synchronized void ensureSubscription(String token) {

        validateToken(token);

        removeExpiredSubscriptions();

        if (!activeSubscriptions.containsKey(token)
                && activeSubscriptions.size()
                    >= MAX_MANAGED_SUBSCRIPTIONS) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Market subscription capacity reached"
            );
        }

        try {

            var status = webSocketClient.getStatus();

            boolean connected = Boolean.TRUE.equals(
                    status.get("connected")
            );

            boolean running = Boolean.TRUE.equals(
                    status.get("running")
            );

            if (!connected && !running) {
                webSocketClient.connect();
            }

            status = webSocketClient.getStatus();

            if (!Boolean.TRUE.equals(status.get("connected"))) {

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Market data provider is connecting"
                );
            }

            webSocketClient.subscribe(token);

            activeSubscriptions.put(
                    token,
                    Instant.now()
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (RuntimeException exception) {

            log.warn(
                    "Market subscription failed for token {}",
                    token
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Market data subscription unavailable"
            );
        }
    }

    private void validateToken(String token) {

        if (token == null
                || !token.matches("[0-9]{1,25}")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid instrument token"
            );
        }
    }

    @Scheduled(
            fixedDelay = 30000,
            initialDelay = 30000
    )
    public synchronized void removeExpiredSubscriptions() {

        Instant expiryTime =
                Instant.now().minus(SUBSCRIPTION_TTL);

        var iterator =
                activeSubscriptions.entrySet().iterator();

        while (iterator.hasNext()) {

            var entry = iterator.next();

            if (entry.getValue().isAfter(expiryTime)) {
                continue;
            }

            try {

                webSocketClient.unsubscribe(entry.getKey());

                log.debug(
                        "Expired market subscription removed: {}",
                        entry.getKey()
                );

                iterator.remove();

            } catch (RuntimeException exception) {

                log.warn(
                        "Unable to remove expired subscription: {}",
                        entry.getKey()
                );
            }
        }
    }

    public synchronized void removeSubscription(String token) {

        webSocketClient.unsubscribe(token);

        activeSubscriptions.remove(token);
    }

    public synchronized void disconnect() {

        webSocketClient.disconnect();

        activeSubscriptions.clear();
    }

    public synchronized Map<String, Object> getManagedStatus() {

        return Map.of(
                "managedSubscriptionCount",
                activeSubscriptions.size(),

                "maximumManagedSubscriptions",
                MAX_MANAGED_SUBSCRIPTIONS,

                "subscriptionTtlSeconds",
                SUBSCRIPTION_TTL.toSeconds(),

                "managedTokens",
                Set.copyOf(activeSubscriptions.keySet())
        );
    }
}