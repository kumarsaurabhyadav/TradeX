package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(

    name = "tradex.notifications.cleanup.enabled",

    havingValue = "true",

    matchIfMissing = true

)
public class PaperNotificationCleanupScheduler {

    private static final int RETENTION_DAYS = 30;

    private static final int BATCH_SIZE = 1000;

    private static final int MAX_BATCHES = 20;


    private final PaperNotificationCleanupService cleanupService;


// ==========================================
// AUTOMATIC NOTIFICATION CLEANUP
// ==========================================

    @Scheduled(

        cron = "${tradex.notifications.cleanup.cron:0 0 3 * * *}",

        zone = "Asia/Kolkata"

    )
    public void cleanupExpiredNotifications() {

        Instant cutoff = Instant.now()

            .minus(
                RETENTION_DAYS,
                ChronoUnit.DAYS
            );


        int totalDeleted = 0;


        try {

            for (int batch = 0; batch < MAX_BATCHES; batch++) {

                int deleted = cleanupService.deleteExpiredBatch(

                    cutoff,

                    BATCH_SIZE

                );


                totalDeleted += deleted;


                if (deleted < BATCH_SIZE) {

                    break;

                }

            }


            log.info(

                "Notification cleanup completed. Deleted {} expired notifications.",

                totalDeleted

            );


        } catch (RuntimeException exception) {

            log.error(

                "Notification cleanup failed after deleting {} notifications.",

                totalDeleted,

                exception

            );

        }

    }

}