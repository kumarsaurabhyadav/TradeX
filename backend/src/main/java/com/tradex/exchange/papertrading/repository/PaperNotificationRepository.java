package com.tradex.exchange.papertrading.repository;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.tradex.exchange.papertrading.model.PaperNotification;


@Repository
public interface PaperNotificationRepository

    extends JpaRepository<PaperNotification, String> {


    // ======================================
    // VISIBLE NOTIFICATION HISTORY
    // ======================================

    Page<PaperNotification>

        findByUserIdAndDismissedAtIsNullAndOccurredAtGreaterThanEqualOrderByOccurredAtDescEventIdDesc(

            Long userId,

            Instant occurredAt,

            Pageable pageable

        );


    // ======================================
    // VERIFY NOTIFICATION OWNERSHIP
    // ======================================

    boolean existsByEventIdAndUserId(

        String eventId,

        Long userId

    );


    // ======================================
    // COUNT UNREAD NOTIFICATIONS
    // ======================================

    long countByUserIdAndReadAtIsNullAndDismissedAtIsNullAndOccurredAtGreaterThanEqual(

        Long userId,

        Instant occurredAt

    );


    // ======================================
    // MARK SINGLE NOTIFICATION AS READ
    // ======================================

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Query("""
        UPDATE PaperNotification n

        SET n.readAt = :timestamp

        WHERE n.eventId = :eventId

        AND n.userId = :userId

        AND n.readAt IS NULL

        AND n.dismissedAt IS NULL
        """)
    int markAsRead(

        @Param("eventId")
        String eventId,

        @Param("userId")
        Long userId,

        @Param("timestamp")
        Instant timestamp

    );


    // ======================================
    // MARK ALL NOTIFICATIONS AS READ
    // ======================================

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Query("""
        UPDATE PaperNotification n

        SET n.readAt = :timestamp

        WHERE n.userId = :userId

        AND n.readAt IS NULL

        AND n.dismissedAt IS NULL
        """)
    int markAllAsRead(

        @Param("userId")
        Long userId,

        @Param("timestamp")
        Instant timestamp

    );


    // ======================================
    // DISMISS SINGLE NOTIFICATION
    // ======================================

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Query("""
        UPDATE PaperNotification n

        SET n.dismissedAt = :timestamp

        WHERE n.eventId = :eventId

        AND n.userId = :userId

        AND n.dismissedAt IS NULL
        """)
    int dismissNotification(

        @Param("eventId")
        String eventId,

        @Param("userId")
        Long userId,

        @Param("timestamp")
        Instant timestamp

    );


    // ======================================
    // DISMISS ALL NOTIFICATIONS
    // ======================================

    @Modifying(
        clearAutomatically = true,
        flushAutomatically = true
    )
    @Query("""
        UPDATE PaperNotification n

        SET n.dismissedAt = :timestamp

        WHERE n.userId = :userId

        AND n.dismissedAt IS NULL
        """)
    int dismissAllNotifications(

        @Param("userId")
        Long userId,

        @Param("timestamp")
        Instant timestamp

    );

}