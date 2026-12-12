package com.tradex.exchange.papertrading.dto;

import java.time.Instant;

import com.tradex.exchange.papertrading.event.PaperTradingEventType;


public record PaperNotificationHistoryResponse(

    String eventId,

    String source,

    PaperTradingEventType eventType,

    Long orderId,

    Long stockId,

    String symbol,

    String message,

    boolean refreshRequired,

    Instant occurredAt,

    Instant publishedAt,

    boolean read,

    Instant readAt

) {

}