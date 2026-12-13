package com.tradex.exchange.papertrading.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Timestamp;
import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;


@SpringBootTest
@ActiveProfiles("test")
class PaperNotificationCleanupIntegrationTest {

    private static final Long USER_ID = 900011L;

    private static final String OLD_EVENT_ID =
        "00000000-0000-0000-0000-000000000001";

    private static final String RECENT_EVENT_ID =
        "00000000-0000-0000-0000-000000000002";


    @Autowired
    private JdbcTemplate jdbcTemplate;


    @Autowired
    private PaperNotificationCleanupService cleanupService;


    @BeforeEach
    void setUp() {

        jdbcTemplate.update(
            """
            INSERT INTO users (
                id,
                full_name,
                email,
                password_hash,
                role,
                status
            )
            VALUES (?, ?, ?, ?, 'TRADER', 'ACTIVE')
            ON CONFLICT (id) DO UPDATE
            SET email = EXCLUDED.email
            """,
            USER_ID,
            "Cleanup Test",
            "cleanup-test@example.com",
            "test-password"
        );

    }


    @AfterEach
    void tearDown() {

        jdbcTemplate.update(
            "DELETE FROM paper_notifications WHERE user_id = ?",
            USER_ID
        );

        jdbcTemplate.update(
            "DELETE FROM users WHERE id = ?",
            USER_ID
        );

    }


    @Test
    void deletesOnlyNotificationsOlderThanCutoff() {

        Instant cutoff =
            Instant.parse("2026-01-05T10:00:00Z");

        insertNotification(
            OLD_EVENT_ID,
            cutoff.minusSeconds(1)
        );

        insertNotification(
            RECENT_EVENT_ID,
            cutoff.plusSeconds(1)
        );

        assertEquals(
            1,
            cleanupService.deleteExpiredBatch(cutoff, 100)
        );

        assertEquals(
            0,
            jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM paper_notifications
                WHERE event_id = ?
                """,
                Integer.class,
                OLD_EVENT_ID
            )
        );

        assertEquals(
            1,
            jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM paper_notifications
                WHERE event_id = ?
                """,
                Integer.class,
                RECENT_EVENT_ID
            )
        );

    }


    private void insertNotification(
        String eventId,
        Instant occurredAt
    ) {

        jdbcTemplate.update(
            """
            INSERT INTO paper_notifications (
                event_id,
                user_id,
                event_type,
                order_id,
                stock_id,
                occurred_at
            )
            VALUES (?, ?, 'ORDER_PLACED', ?, ?, ?)
            """,
            eventId,
            USER_ID,
            1L,
            1L,
            Timestamp.from(occurredAt)
        );

    }

}
