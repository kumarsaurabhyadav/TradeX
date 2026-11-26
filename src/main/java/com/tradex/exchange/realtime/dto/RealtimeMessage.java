package com.tradex.exchange.realtime.dto;

import java.time.Instant;
import java.util.UUID;

import com.tradex.exchange.realtime.model.RealtimeEventType;

public record RealtimeMessage<T>(

    String eventId,

    RealtimeEventType eventType,

    Instant timestamp,

    T data

) {

    public static <T> RealtimeMessage<T> of(

        RealtimeEventType eventType,

        T data

    ) {

        return new RealtimeMessage<>(

            UUID.randomUUID().toString(),

            eventType,

            Instant.now(),

            data
        );
    }
}