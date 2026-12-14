package com.tradex.exchange.papertrading.service;

import java.time.Instant;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype
    .Service;
import org.springframework.transaction.annotation
    .Propagation;
import org.springframework.transaction.annotation
    .Transactional;
import org.springframework.transaction.event
    .TransactionPhase;
import org.springframework.transaction.event
    .TransactionalEventListener;

import com.tradex.exchange.papertrading.dto
    .PaperTradingNotification;
import com.tradex.exchange.papertrading.event
    .PaperTradingEvent;
import com.tradex.exchange.stock.model
    .Stock;
import com.tradex.exchange.stock.repository
    .StockRepository;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Service
@RequiredArgsConstructor
@Slf4j
public class PaperTradingEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    private final UserRepository userRepository;

    private final StockRepository stockRepository;


    // ==========================================
    // HANDLE COMMITTED PAPER TRADING EVENT
    // ==========================================

    @Async("realtimeExecutor")

    @TransactionalEventListener(

        phase = TransactionPhase.AFTER_COMMIT,

        fallbackExecution = false

    )

    @Transactional(

        propagation = Propagation.REQUIRES_NEW,

        readOnly = true

    )

    public void handlePaperTradingEvent(

        PaperTradingEvent event

    ) {

        try {

            User user = userRepository

                .findById(event.userId())

                .orElse(null);


            if (user == null) {

                log.warn(

                    "Paper trading notification skipped: user {} not found",

                    event.userId()

                );

                return;
            }

            if (user.getStatus() != UserStatus.ACTIVE) {

                log.debug(
                    "Paper trading notification skipped: user {} is not active",
                    event.userId()
                );

                return;
            }


            String symbol = stockRepository

                .findById(event.stockId())

                .map(Stock::getSymbol)

                .orElse("UNKNOWN");


            PaperTradingNotification notification =

                new PaperTradingNotification(

                    event.eventId(),

                    "PAPER_TRADING",

                    event.eventType(),

                    event.orderId(),

                    event.stockId(),

                    symbol,

                    createMessage(event, symbol),

                    true,

                    event.occurredAt(),

                    Instant.now()

                );


            // Send only to the authenticated owner.

            messagingTemplate.convertAndSendToUser(

                user.getEmail(),

                "/queue/orders",

                notification

            );


            log.debug(

                "Paper trading event published: eventId={}, type={}, orderId={}",

                event.eventId(),

                event.eventType(),

                event.orderId()

            );

        } catch (RuntimeException exception) {

            log.error(

                "Failed to publish paper trading event: eventId={}, orderId={}",

                event.eventId(),

                event.orderId(),

                exception

            );
        }
    }


    // ==========================================
    // CREATE NOTIFICATION MESSAGE
    // ==========================================

    private String createMessage(

        PaperTradingEvent event,

        String symbol

    ) {

        return switch (event.eventType()) {

            case ORDER_PLACED ->

                "Your " + symbol +

                " paper order has been placed.";


            case ORDER_EXECUTED ->

                "Your " + symbol +

                " paper order has been executed.";


            case ORDER_CANCELLED ->

                "Your " + symbol +

                " paper order has been cancelled.";


            case ORDER_REJECTED ->

                "Your " + symbol +

                " paper order has been rejected.";

        };
    }
}