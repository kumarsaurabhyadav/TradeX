package com.tradex.exchange.papertrading.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.tradex.exchange.papertrading.model.PaperNotification;


public interface PaperNotificationCleanupRepository

    extends Repository<PaperNotification, String> {


    @Modifying
    @Query(
        value = """
            DELETE FROM paper_notifications

            WHERE event_id IN (

                SELECT event_id

                FROM paper_notifications

                WHERE occurred_at < :cutoff

                ORDER BY occurred_at ASC

                LIMIT :batchSize

            )
            """,
        nativeQuery = true
    )
    int deleteExpiredBatch(

        @Param("cutoff")
        Instant cutoff,

        @Param("batchSize")
        int batchSize

    );

}