package com.tradex.exchange.papertrading.controller;

import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperNotificationHistoryResponse;
import com.tradex.exchange.papertrading.service.PaperNotificationHistoryService;
import com.tradex.exchange.papertrading.service.PaperNotificationManagementService;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;


@RestController
@RequestMapping("/api/v1/paper-notifications")
@RequiredArgsConstructor
public class PaperNotificationController {

    private final PaperNotificationHistoryService historyService;

    private final PaperNotificationManagementService managementService;

    private final UserRepository userRepository;


    // ======================================
    // GET NOTIFICATION HISTORY
    // ======================================

    @GetMapping
    public Page<PaperNotificationHistoryResponse> getMyNotifications(

        Authentication authentication,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        if (

            page < 0 ||

            size < 1 ||

            size > 100

        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Invalid pagination parameters"

            );

        }


        return historyService.getMyNotifications(

            getUserId(authentication),

            PageRequest.of(page, size)

        );

    }


    // ======================================
    // GET UNREAD COUNT
    // ======================================

    @GetMapping("/unread/count")
    public Map<String, Long> getUnreadCount(

        Authentication authentication

    ) {

        long unreadCount =

            historyService.getUnreadCount(

                getUserId(authentication)

            );


        return Map.of(

            "unreadCount",

            unreadCount

        );

    }


    // ======================================
    // MARK SINGLE NOTIFICATION AS READ
    // ======================================

    @PatchMapping("/{eventId}/read")
    public ResponseEntity<Void> markAsRead(

        @PathVariable String eventId,

        Authentication authentication

    ) {

        managementService.markAsRead(

            getUserId(authentication),

            eventId

        );


        return ResponseEntity.noContent().build();

    }


    // ======================================
    // MARK ALL NOTIFICATIONS AS READ
    // ======================================

    @PatchMapping("/read-all")
    public Map<String, Integer> markAllAsRead(

        Authentication authentication

    ) {

        int updatedCount =

            managementService.markAllAsRead(

                getUserId(authentication)

            );


        return Map.of(

            "updatedCount",

            updatedCount

        );

    }


    // ======================================
    // DISMISS SINGLE NOTIFICATION
    // ======================================

    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> dismissNotification(

        @PathVariable String eventId,

        Authentication authentication

    ) {

        managementService.dismissNotification(

            getUserId(authentication),

            eventId

        );


        return ResponseEntity.noContent().build();

    }


    // ======================================
    // DISMISS ALL NOTIFICATIONS
    // ======================================

    @DeleteMapping
    public Map<String, Integer> dismissAllNotifications(

        Authentication authentication

    ) {

        int dismissedCount =

            managementService.dismissAllNotifications(

                getUserId(authentication)

            );


        return Map.of(

            "dismissedCount",

            dismissedCount

        );

    }


    // ======================================
    // RESOLVE AUTHENTICATED USER
    // ======================================

    private Long getUserId(

        Authentication authentication

    ) {

        if (

            authentication == null ||

            !authentication.isAuthenticated()

        ) {

            throw new ResponseStatusException(

                HttpStatus.UNAUTHORIZED,

                "Authentication required"

            );

        }


        return userRepository

            .findByEmail(authentication.getName())

            .orElseThrow(() ->

                new ResponseStatusException(

                    HttpStatus.UNAUTHORIZED,

                    "User not found"

                )

            )

            .getId();

    }

}