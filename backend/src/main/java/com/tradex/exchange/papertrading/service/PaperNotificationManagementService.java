package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.repository.PaperNotificationRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional
public class PaperNotificationManagementService {

    private final PaperNotificationRepository notificationRepository;


    // ======================================
    // MARK SINGLE NOTIFICATION AS READ
    // ======================================

    public void markAsRead(

        Long userId,

        String eventId

    ) {

        validateOwnership(userId, eventId);


        notificationRepository.markAsRead(

            eventId,

            userId,

            Instant.now()

        );

    }


    // ======================================
    // MARK ALL NOTIFICATIONS AS READ
    // ======================================

    public int markAllAsRead(Long userId) {

        return notificationRepository.markAllAsRead(

            userId,

            Instant.now()

        );

    }


    // ======================================
    // DISMISS SINGLE NOTIFICATION
    // ======================================

    public void dismissNotification(

        Long userId,

        String eventId

    ) {

        validateOwnership(userId, eventId);


        notificationRepository.dismissNotification(

            eventId,

            userId,

            Instant.now()

        );

    }


    // ======================================
    // DISMISS ALL NOTIFICATIONS
    // ======================================

    public int dismissAllNotifications(Long userId) {

        return notificationRepository.dismissAllNotifications(

            userId,

            Instant.now()

        );

    }


    // ======================================
    // VALIDATE EVENT ID AND OWNERSHIP
    // ======================================

    private void validateOwnership(

        Long userId,

        String eventId

    ) {

        if (eventId == null || eventId.length() != 36) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid notification ID"

            );

        }


        try {

            UUID parsedId = UUID.fromString(eventId);

            if (!parsedId.toString().equals(eventId)) {

                throw new IllegalArgumentException();

            }

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid notification ID"

            );

        }


        boolean exists =

            notificationRepository.existsByEventIdAndUserId(

                eventId,

                userId

            );


        if (!exists) {

            throw new ResponseStatusException(

                HttpStatus.NOT_FOUND,

                "Notification not found"

            );

        }

    }

}