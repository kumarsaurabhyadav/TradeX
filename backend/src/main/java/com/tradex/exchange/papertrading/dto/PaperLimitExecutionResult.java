package com.tradex.exchange.papertrading.dto;

import java.time.Instant;

public record PaperLimitExecutionResult(

    int instrumentsScanned,

    int quotesAvailable,

    int eligibleOrders,

    int executedOrders,

    int skippedOrders,

    int failedOrders,

    Instant startedAt,

    Instant completedAt

) {

    public long durationMillis() {

        return java.time.Duration.between(
            startedAt,
            completedAt
        ).toMillis();
    }
}