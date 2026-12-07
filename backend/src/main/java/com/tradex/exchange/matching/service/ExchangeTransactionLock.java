package com.tradex.exchange.matching.service;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class ExchangeTransactionLock {

    private static final long EXCHANGE_LOCK_KEY =
        20261126001L;

    private final JdbcTemplate jdbcTemplate;

    public void acquire() {

        if (
            !TransactionSynchronizationManager
                .isActualTransactionActive()
        ) {
            throw new IllegalStateException(
                "Exchange lock requires an active transaction"
            );
        }

        jdbcTemplate.query(
            "SELECT pg_advisory_xact_lock(?)",
            rs -> {
                // Lock acquired.
            },
            EXCHANGE_LOCK_KEY
        );
    }
}