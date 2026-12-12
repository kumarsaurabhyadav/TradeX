package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.papertrading.dto.PaperNotificationHistoryResponse;
import com.tradex.exchange.papertrading.model.PaperNotification;
import com.tradex.exchange.papertrading.repository.PaperNotificationRepository;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaperNotificationHistoryService {

    private static final int RETENTION_DAYS = 30;

    private final PaperNotificationRepository notificationRepository;

    private final StockRepository stockRepository;


    // ======================================
    // GET NOTIFICATION HISTORY
    // ======================================

    public Page<PaperNotificationHistoryResponse> getMyNotifications(

        Long userId,

        Pageable pageable

    ) {

        Instant cutoff = Instant.now()

            .minus(
                RETENTION_DAYS,
                ChronoUnit.DAYS
            );


        Page<PaperNotification> notifications =

            notificationRepository

                .findByUserIdAndDismissedAtIsNullAndOccurredAtGreaterThanEqualOrderByOccurredAtDescEventIdDesc(

                    userId,

                    cutoff,

                    pageable

                );


        var stockIds = notifications.getContent()

            .stream()

            .map(PaperNotification::getStockId)

            .distinct()

            .toList();


        Map<Long, String> stockSymbols =

            stockRepository.findAllById(stockIds)

                .stream()

                .collect(

                    Collectors.toMap(

                        Stock::getId,

                        Stock::getSymbol

                    )

                );


        return notifications.map(notification ->

            toResponse(

                notification,

                stockSymbols.getOrDefault(

                    notification.getStockId(),

                    "UNKNOWN"

                )

            )

        );

    }


    // ======================================
    // GET UNREAD NOTIFICATION COUNT
    // ======================================

    public long getUnreadCount(Long userId) {

        Instant cutoff = Instant.now()

            .minus(
                RETENTION_DAYS,
                ChronoUnit.DAYS
            );


        return notificationRepository

            .countByUserIdAndReadAtIsNullAndDismissedAtIsNullAndOccurredAtGreaterThanEqual(

                userId,

                cutoff

            );

    }


    // ======================================
    // CONVERT TO REST RESPONSE
    // ======================================

    private PaperNotificationHistoryResponse toResponse(

        PaperNotification notification,

        String symbol

    ) {

        return new PaperNotificationHistoryResponse(

            notification.getEventId(),

            "PAPER_TRADING",

            notification.getEventType(),

            notification.getOrderId(),

            notification.getStockId(),

            symbol,

            createMessage(notification, symbol),

            true,

            notification.getOccurredAt(),

            null,

            notification.isRead(),

            notification.getReadAt()

        );

    }


    // ======================================
    // CREATE NOTIFICATION MESSAGE
    // ======================================

    private String createMessage(

        PaperNotification notification,

        String symbol

    ) {

        return switch (notification.getEventType()) {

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