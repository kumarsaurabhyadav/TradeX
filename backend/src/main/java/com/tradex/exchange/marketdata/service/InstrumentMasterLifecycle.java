package com.tradex.exchange.marketdata.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "angelone.instrument-master.auto-refresh-enabled",
    havingValue = "true"
)
public class InstrumentMasterLifecycle {

    private final InstrumentService instrumentService;

    // ==========================================
    // BACKGROUND STARTUP PRELOADING
    // ==========================================

    @Async("instrumentMasterExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void preloadInstruments() {

        log.info(
            "Starting background instrument master preload"
        );

        try {

            instrumentService.ensureLoaded();

            log.info(
                "Instrument master preload completed: count={}",
                instrumentService.getInstrumentCount()
            );

        } catch (RuntimeException exception) {

            log.warn(
                "Instrument master preload failed: type={}",
                exception.getClass().getSimpleName()
            );
        }
    }

    // ==========================================
    // SCHEDULED INSTRUMENT REFRESH
    // ==========================================

    @Scheduled(
        cron = "${angelone.instrument-master.refresh-cron}",
        zone = "Asia/Kolkata"
    )
    public void scheduledRefresh() {

        log.info(
            "Starting scheduled instrument master refresh"
        );

        try {

            int count =
                instrumentService.refreshInstruments();

            log.info(
                "Scheduled instrument refresh completed: count={}",
                count
            );

        } catch (RuntimeException exception) {

            log.warn(
                "Scheduled instrument refresh failed: "
                + "retainedCount={}, exceptionType={}",

                instrumentService.getInstrumentCount(),

                exception.getClass().getSimpleName()
            );
        }
    }

    // ==========================================
    // RECOVER FAILED INITIAL LOAD
    // ==========================================

    @Scheduled(
        fixedDelayString =
            "${angelone.instrument-master.retry-delay-ms:60000}",

        initialDelayString =
            "${angelone.instrument-master.retry-delay-ms:60000}"
    )
    public void recoverInitialLoad() {

        if (instrumentService.isLoaded()) {
            return;
        }

        try {

            instrumentService.ensureLoaded();

        } catch (RuntimeException exception) {

            log.warn(
                "Instrument master recovery failed: type={}",
                exception.getClass().getSimpleName()
            );
        }
    }
}