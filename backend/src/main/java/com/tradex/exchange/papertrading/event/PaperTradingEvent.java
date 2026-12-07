package com.tradex.exchange.papertrading.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;


public record PaperTradingEvent(

    String eventId,

    PaperTradingEventType eventType,

    Long userId,

    Long orderId,

    Long stockId,

    Instant occurredAt

) {

    public PaperTradingEvent {

        Objects.requireNonNull(eventId);

        Objects.requireNonNull(eventType);

        Objects.requireNonNull(userId);

        Objects.requireNonNull(orderId);

        Objects.requireNonNull(stockId);

        Objects.requireNonNull(occurredAt);

        if (userId <= 0) {

            throw new IllegalArgumentException(
                "Invalid user ID"
            );
        }

        if (orderId <= 0) {

            throw new IllegalArgumentException(
                "Invalid order ID"
            );
        }

        if (stockId <= 0) {

            throw new IllegalArgumentException(
                "Invalid stock ID"
            );
        }
    }


    public static PaperTradingEvent create(

        PaperTradingEventType eventType,

        Long userId,

        Long orderId,

        Long stockId

    ) {

        return new PaperTradingEvent(

            UUID.randomUUID().toString(),

            eventType,

            userId,

            orderId,

            stockId,

            Instant.now()

        );
    }
}