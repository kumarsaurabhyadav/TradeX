package com.tradex.exchange.marketdata.service;

import java.time.Duration;

import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.exception.ProviderRateLimitException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HistoricalRateLimiter {

    private static final long REQUEST_INTERVAL_NANOS =
        Duration.ofSeconds(2).toNanos();

    private static final long COOLDOWN_NANOS =
        Duration.ofSeconds(10).toNanos();

    private long lastRequestTime;

    private long cooldownStartedAt;

    private boolean requestRecorded;

    private boolean cooldownActive;


    // ==========================================
    // ACQUIRE PROVIDER REQUEST PERMISSION
    // ==========================================

    public synchronized void acquire() {

        long now = System.nanoTime();

        if (cooldownActive) {

            long elapsed = now - cooldownStartedAt;

            if (elapsed < COOLDOWN_NANOS) {

                throw new ProviderRateLimitException(
                    "Historical market data provider is cooling down"
                );
            }

            cooldownActive = false;
        }

        if (requestRecorded) {

            long elapsed = now - lastRequestTime;

            if (elapsed < REQUEST_INTERVAL_NANOS) {

                throw new ProviderRateLimitException(
                    "Historical request frequency exceeded. "
                    + "Please try again shortly."
                );
            }
        }

        lastRequestTime = now;

        requestRecorded = true;
    }


    // ==========================================
    // ACTIVATE PROVIDER COOLDOWN
    // ==========================================

    public synchronized void activateCooldown() {

        cooldownStartedAt = System.nanoTime();

        cooldownActive = true;

        log.warn(
            "Historical market data provider cooldown activated "
            + "for 10 seconds"
        );
    }


    // ==========================================
    // CHECK COOLDOWN STATUS
    // ==========================================

    public synchronized boolean isCoolingDown() {

        if (!cooldownActive) {

            return false;
        }

        long elapsed =
            System.nanoTime() - cooldownStartedAt;

        if (elapsed >= COOLDOWN_NANOS) {

            cooldownActive = false;

            return false;
        }

        return true;
    }
}