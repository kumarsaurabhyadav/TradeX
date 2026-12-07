package com.tradex.exchange.marketdata.service;

import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import com.tradex.exchange.marketdata.exception.ProviderRateLimitException;

@Component
public class MarketQuoteRateLimiter {

    private static final long MIN_INTERVAL_NANOS =
        TimeUnit.MILLISECONDS.toNanos(1100);

    private static final long COOLDOWN_NANOS =
        TimeUnit.SECONDS.toNanos(10);

    private long lastRequestNanos;

    private long cooldownStartedNanos;

    private boolean requestMade;

    private boolean coolingDown;


    public synchronized void acquire() {

        long now = System.nanoTime();

        if (coolingDown) {

            if (
                now - cooldownStartedNanos <
                COOLDOWN_NANOS
            ) {

                throw new ProviderRateLimitException(
                    "Market quote provider is cooling down"
                );
            }

            coolingDown = false;
        }

        if (
            requestMade &&
            now - lastRequestNanos < MIN_INTERVAL_NANOS
        ) {

            throw new ProviderRateLimitException(
                "Market quote request limit exceeded"
            );
        }

        lastRequestNanos = now;

        requestMade = true;
    }


    public synchronized void activateCooldown() {

        cooldownStartedNanos = System.nanoTime();

        coolingDown = true;
    }


    public synchronized boolean isCoolingDown() {

        return coolingDown &&
            System.nanoTime() - cooldownStartedNanos
                < COOLDOWN_NANOS;
    }
}