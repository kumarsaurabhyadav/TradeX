package com.tradex.exchange.admin.dto;

import java.time.Instant;

public record AdminSystemHealthResponse(

    String application,

    String status,

    String tradingMode,

    DatabaseHealth database,

    RuntimeHealth runtime,

    Instant checkedAt

) {

    public record DatabaseHealth(

        String status,

        Long responseTimeMs

    ) {}


    public record RuntimeHealth(

        long uptimeSeconds,

        int availableProcessors,

        long usedMemoryBytes,

        long committedMemoryBytes,

        long maxMemoryBytes,

        double heapUsagePercentage,

        int activeThreads

    ) {}

}