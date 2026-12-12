package com.tradex.exchange.papertrading.service;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tradex.exchange.papertrading.repository.PaperNotificationCleanupRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class PaperNotificationCleanupService {

    private final PaperNotificationCleanupRepository cleanupRepository;


    @Transactional
    public int deleteExpiredBatch(

        Instant cutoff,

        int batchSize

    ) {

        if (cutoff == null) {

            throw new IllegalArgumentException(
                "Notification cutoff is required"
            );

        }


        if (batchSize < 1 || batchSize > 5000) {

            throw new IllegalArgumentException(
                "Invalid notification cleanup batch size"
            );

        }


        return cleanupRepository.deleteExpiredBatch(

            cutoff,

            batchSize

        );

    }

}