package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperLimitExecutionResult;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaperLimitExecutionProcessor {

    private final MarketSessionService marketSessionService;

    private final PaperLimitOrderScanner orderScanner;

    private final PaperBatchQuoteService batchQuoteService;

    private final PaperExecutionService executionService;


    public PaperLimitExecutionResult processOpenOrders() {

        Instant startedAt = Instant.now();

        if (!marketSessionService.isMarketOpen()) {

            return new PaperLimitExecutionResult(

                0, 0, 0, 0, 0, 0,

                startedAt,

                Instant.now()
            );
        }

        List<Stock> instruments =
            orderScanner.findActiveInstruments();

        if (instruments.isEmpty()) {

            return new PaperLimitExecutionResult(

                0, 0, 0, 0, 0, 0,

                startedAt,

                Instant.now()
            );
        }

        Map<Long, PaperExecutionQuote> quotes =
            batchQuoteService.getQuotes(instruments);

        int eligibleOrders = 0;

        int executedOrders = 0;

        int skippedOrders = 0;

        int failedOrders = 0;


        for (Stock stock : instruments) {

            if (!marketSessionService.isMarketOpen()) {

                break;
            }

            PaperExecutionQuote quote =
                quotes.get(stock.getId());

            if (quote == null) {

                continue;
            }

            List<Long> orderIds =
                orderScanner.findEligibleOrderIds(

                    stock.getId(),

                    quote.price()
                );

            eligibleOrders += orderIds.size();


            for (Long orderId : orderIds) {

                try {

                    PaperOrder order =
                        executionService.executeOrder(

                            orderId,

                            quote
                        );

                    if (order.getStatus() ==
                        PaperOrderStatus.FILLED) {

                        executedOrders++;

                    } else {

                        skippedOrders++;
                    }

                } catch (ResponseStatusException exception) {

                    int status =
                        exception.getStatusCode().value();

                    if (status == 409 ||
                        status == 404 ||
                        status == 503) {

                        skippedOrders++;

                        log.debug(
                            "Paper order {} skipped: {}",
                            orderId,
                            exception.getReason()
                        );

                    } else {

                        failedOrders++;

                        log.warn(
                            "Paper order {} failed: {}",
                            orderId,
                            exception.getMessage()
                        );
                    }

                } catch (RuntimeException exception) {

                    failedOrders++;

                    log.error(
                        "Paper execution failed for order {}",
                        orderId,
                        exception
                    );
                }
            }
        }

        return new PaperLimitExecutionResult(

            instruments.size(),

            quotes.size(),

            eligibleOrders,

            executedOrders,

            skippedOrders,

            failedOrders,

            startedAt,

            Instant.now()
        );
    }
}