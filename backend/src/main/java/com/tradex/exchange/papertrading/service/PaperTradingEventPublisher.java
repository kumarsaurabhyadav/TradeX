package com.tradex.exchange.papertrading.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support
    .TransactionSynchronizationManager;

import com.tradex.exchange.papertrading.event
    .PaperTradingEvent;
import com.tradex.exchange.papertrading.event
    .PaperTradingEventType;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperTradingEventPublisher {

    private final ApplicationEventPublisher eventPublisher;


    // ==========================================
    // ORDER PLACED
    // ==========================================

    public void publishOrderPlaced(

        Long userId,

        Long orderId,

        Long stockId

    ) {

        publish(

            PaperTradingEventType.ORDER_PLACED,

            userId,

            orderId,

            stockId

        );
    }


    // ==========================================
    // ORDER EXECUTED
    // ==========================================

    public void publishOrderExecuted(

        Long userId,

        Long orderId,

        Long stockId

    ) {

        publish(

            PaperTradingEventType.ORDER_EXECUTED,

            userId,

            orderId,

            stockId

        );
    }


    // ==========================================
    // ORDER CANCELLED
    // ==========================================

    public void publishOrderCancelled(

        Long userId,

        Long orderId,

        Long stockId

    ) {

        publish(

            PaperTradingEventType.ORDER_CANCELLED,

            userId,

            orderId,

            stockId

        );
    }


    // ==========================================
    // ORDER REJECTED
    // ==========================================

    public void publishOrderRejected(

        Long userId,

        Long orderId,

        Long stockId

    ) {

        publish(

            PaperTradingEventType.ORDER_REJECTED,

            userId,

            orderId,

            stockId

        );
    }


    // ==========================================
    // INTERNAL EVENT PUBLISHING
    // ==========================================

    private void publish(

        PaperTradingEventType eventType,

        Long userId,

        Long orderId,

        Long stockId

    ) {

        if (

            !TransactionSynchronizationManager
                .isActualTransactionActive()

            ||

            !TransactionSynchronizationManager
                .isSynchronizationActive()

        ) {

            throw new IllegalStateException(

                "Paper trading events require an active transaction"

            );
        }


        PaperTradingEvent event =

            PaperTradingEvent.create(

                eventType,

                userId,

                orderId,

                stockId

            );


        eventPublisher.publishEvent(event);
    }
}