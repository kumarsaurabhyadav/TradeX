package com.tradex.exchange.marketdata.dto;

import java.time.Duration;
import java.time.Instant;

public record AngelOneSession(

    String jwtToken,

    String refreshToken,

    String feedToken,

    Instant authenticatedAt,

    Instant expiresAt

) {

    // Backward-compatible constructor.

    public AngelOneSession(
        String jwtToken,
        String refreshToken,
        String feedToken,
        Instant authenticatedAt
    ) {

        this(
            jwtToken,
            refreshToken,
            feedToken,
            authenticatedAt,
            null
        );
    }


    // ==========================================
    // SESSION EXPIRATION
    // ==========================================

    public boolean isExpired() {

        return expiresAt == null
            || !Instant.now().isBefore(expiresAt);
    }


    // ==========================================
    // PROACTIVE SESSION RENEWAL
    // ==========================================

    public boolean expiresWithin(Duration duration) {

        if (expiresAt == null) {
            return true;
        }

        return !Instant.now()
            .plus(duration)
            .isBefore(expiresAt);
    }


    // ==========================================
    // REMAINING SESSION LIFETIME
    // ==========================================

    public long remainingLifetimeSeconds() {

        if (expiresAt == null) {
            return 0;
        }

        return Math.max(
            0,
            Duration.between(
                Instant.now(),
                expiresAt
            ).getSeconds()
        );
    }


    // ==========================================
    // PROTECT SESSION CREDENTIALS
    // ==========================================

    @Override
    public String toString() {

        return "AngelOneSession[credentials=REDACTED]";
    }
}