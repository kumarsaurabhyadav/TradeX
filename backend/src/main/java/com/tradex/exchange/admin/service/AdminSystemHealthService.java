package com.tradex.exchange.admin.service;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.sql.Connection;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.springframework.stereotype.Service;

import com.tradex.exchange.admin.dto.AdminSystemHealthResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminSystemHealthService {

    private final DataSource dataSource;


    // ==========================================
    // SYSTEM HEALTH OVERVIEW
    // ==========================================

    public AdminSystemHealthResponse getSystemHealth() {

        var database = checkDatabase();

        var runtime = getRuntimeHealth();

        String status = "UP".equals(database.status())

            ? "UP"

            : "DEGRADED";

        return new AdminSystemHealthResponse(

            "TradeX",

            status,

            "PAPER_TRADING",

            database,

            runtime,

            Instant.now()

        );

    }


    // ==========================================
    // ACTUAL DATABASE CONNECTIVITY
    // ==========================================

    private AdminSystemHealthResponse.DatabaseHealth
        checkDatabase() {

        long startedAt = System.nanoTime();

        try (
            Connection connection =
                dataSource.getConnection()
        ) {

            boolean valid = connection.isValid(2);

            long elapsedMs =
                TimeUnit.NANOSECONDS.toMillis(

                    System.nanoTime() - startedAt

                );

            return new AdminSystemHealthResponse.DatabaseHealth(

                valid ? "UP" : "DOWN",

                elapsedMs

            );

        } catch (Exception exception) {

            log.warn(

                "Admin database health check failed: {}",

                exception.getClass().getSimpleName()

            );

            return new AdminSystemHealthResponse.DatabaseHealth(

                "DOWN",

                null

            );

        }

    }


    // ==========================================
    // JVM RUNTIME METRICS
    // ==========================================

    private AdminSystemHealthResponse.RuntimeHealth
        getRuntimeHealth() {

        MemoryUsage heap = ManagementFactory

            .getMemoryMXBean()

            .getHeapMemoryUsage();

        long usedMemory = heap.getUsed();

        long committedMemory = heap.getCommitted();

        long maxMemory = heap.getMax();

        double heapUsagePercentage = maxMemory > 0

            ? Math.round(

                ((double) usedMemory / maxMemory)

                    * 10000.0

              ) / 100.0

            : 0.0;

        long uptimeSeconds = ManagementFactory

            .getRuntimeMXBean()

            .getUptime() / 1000;

        int processors = Runtime

            .getRuntime()

            .availableProcessors();

        int activeThreads = ManagementFactory

            .getThreadMXBean()

            .getThreadCount();

        return new AdminSystemHealthResponse.RuntimeHealth(

            uptimeSeconds,

            processors,

            usedMemory,

            committedMemory,

            maxMemory,

            heapUsagePercentage,

            activeThreads

        );

    }

}