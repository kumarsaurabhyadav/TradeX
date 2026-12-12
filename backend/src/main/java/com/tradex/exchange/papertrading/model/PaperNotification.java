package com.tradex.exchange.papertrading.model;

import java.time.Instant;

import com.tradex.exchange.papertrading.event.PaperTradingEvent;
import com.tradex.exchange.papertrading.event.PaperTradingEventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;


@Entity
@Table(name = "paper_notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaperNotification {

    @Id
    @Column(
        name = "event_id",
        nullable = false,
        length = 36,
        updatable = false
    )
    private String eventId;


    @Column(
        name = "user_id",
        nullable = false,
        updatable = false
    )
    private Long userId;


    @Enumerated(EnumType.STRING)
    @Column(
        name = "event_type",
        nullable = false,
        length = 30,
        updatable = false
    )
    private PaperTradingEventType eventType;


    @Column(
        name = "order_id",
        nullable = false,
        updatable = false
    )
    private Long orderId;


    @Column(
        name = "stock_id",
        nullable = false,
        updatable = false
    )
    private Long stockId;


    @Column(
        name = "occurred_at",
        nullable = false,
        updatable = false
    )
    private Instant occurredAt;


    @Column(name = "read_at")
    private Instant readAt;


    @Column(name = "dismissed_at")
    private Instant dismissedAt;


    // ======================================
    // CONSTRUCTOR
    // ======================================

    public PaperNotification(
        PaperTradingEvent event
    ) {

        this.eventId = event.eventId();

        this.userId = event.userId();

        this.eventType = event.eventType();

        this.orderId = event.orderId();

        this.stockId = event.stockId();

        this.occurredAt = event.occurredAt();

    }


    // ======================================
    // NOTIFICATION STATE
    // ======================================

    public boolean isRead() {

        return readAt != null;

    }


    public boolean isDismissed() {

        return dismissedAt != null;

    }


    public void markAsRead(Instant timestamp) {

        if (readAt == null) {

            readAt = timestamp;

        }

    }


    public void dismiss(Instant timestamp) {

        if (dismissedAt == null) {

            dismissedAt = timestamp;

        }

    }

}