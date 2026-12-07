package com.tradex.exchange.papertrading.scheduler;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.tradex.exchange.papertrading.service.MarketSessionService;
import com.tradex.exchange.papertrading.service.PaperLimitExecutionProcessor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(

    prefix = "tradex.paper-trading",

    name = "scheduler-enabled",

    havingValue = "true",

    matchIfMissing = false
)
public class PaperLimitOrderScheduler {

    private final MarketSessionService marketSessionService;

    private final PaperLimitExecutionProcessor executionProcessor;

    private final AtomicBoolean running =
        new AtomicBoolean(false);


    @Scheduled(

        fixedDelayString =
            "${tradex.paper-trading.scan-delay-ms:5000}",

        initialDelayString =
            "${tradex.paper-trading.initial-delay-ms:15000}"
    )
    public void scanOpenOrders() {

        if (!marketSessionService.isMarketOpen()) {

            return;
        }

        if (!running.compareAndSet(false, true)) {

            return;
        }

        try {

            var result =
                executionProcessor.processOpenOrders();

            if (result.instrumentsScanned() > 0) {

                log.info(

                    """
                    Paper limit execution cycle: \
                    instruments={}, quotes={}, \
                    eligible={}, executed={}, \
                    skipped={}, failed={}, duration={}ms
                    """,

                    result.instrumentsScanned(),

                    result.quotesAvailable(),

                    result.eligibleOrders(),

                    result.executedOrders(),

                    result.skippedOrders(),

                    result.failedOrders(),

                    result.durationMillis()
                );
            }

        } catch (RuntimeException exception) {

            log.error(
                "Paper limit execution cycle failed",
                exception
            );

        } finally {

            running.set(false);
        }
    }
}