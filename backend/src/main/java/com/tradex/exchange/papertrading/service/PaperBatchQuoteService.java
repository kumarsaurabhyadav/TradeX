package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaperBatchQuoteService {

    private static final int BATCH_SIZE = 50;

    private final BatchMarketQuoteService batchMarketQuoteService;

    private final PaperExecutionQuoteValidationService
        quoteValidationService;


    private static final List<DateTimeFormatter> TIMESTAMP_FORMATS =
        List.of(

            DateTimeFormatter.ofPattern(
                "dd-MMM-uuuu HH:mm:ss",
                Locale.ENGLISH
            ),

            DateTimeFormatter.ofPattern(
                "uuuu-MM-dd HH:mm:ss"
            ),

            DateTimeFormatter.ISO_LOCAL_DATE_TIME
        );


    public Map<Long, PaperExecutionQuote> getQuotes(

        List<Stock> stocks

    ) {

        if (stocks.isEmpty()) {

            return Map.of();
        }

        Map<Long, PaperExecutionQuote> results =
            new HashMap<>();

        for (int start = 0;
             start < stocks.size();
             start += BATCH_SIZE) {

            int end = Math.min(
                start + BATCH_SIZE,
                stocks.size()
            );

            List<Stock> batch =
                stocks.subList(start, end);

            fetchBatch(batch, results);
        }

        return Map.copyOf(results);
    }


    private void fetchBatch(

        List<Stock> stocks,

        Map<Long, PaperExecutionQuote> results

    ) {

        Map<String, Stock> instrumentMap =
            new HashMap<>();

        for (Stock stock : stocks) {

            instrumentMap.put(

                instrumentKey(
                    stock.getExchange(),
                    stock.getSymbolToken()
                ),

                stock
            );
        }

        List<String> symbols = stocks.stream()
            .map(Stock::getSymbol)
            .toList();

        try {

            var response =
                batchMarketQuoteService.getQuotes(symbols);

            for (MarketQuoteResponse marketQuote :
                response.quotes()) {

                Stock stock = instrumentMap.get(

                    instrumentKey(
                        marketQuote.exchange(),
                        marketQuote.symbolToken()
                    )
                );

                if (stock == null) {

                    continue;
                }

                try {

                    PaperExecutionQuote quote =
                        new PaperExecutionQuote(

                            stock.getId(),

                            marketQuote.exchange(),

                            marketQuote.symbolToken(),

                            marketQuote.ltp(),

                            PaperQuoteSource.ANGEL_ONE_REST,

                            parseTimestamp(
                                marketQuote.exchangeTradeTime()
                            ),

                            marketQuote.fetchedAt(),

                            marketQuote.stale()
                        );

                    quoteValidationService.validateQuote(
                        stock,
                        quote
                    );

                    results.put(
                        stock.getId(),
                        quote
                    );

                } catch (RuntimeException exception) {

                    log.debug(
                        "Skipping invalid quote for {}: {}",
                        stock.getSymbol(),
                        exception.getMessage()
                    );
                }
            }

        } catch (RuntimeException exception) {

            log.warn(
                "Paper quote batch failed for {} instruments: {}",
                stocks.size(),
                exception.getMessage()
            );
        }
    }


    private String instrumentKey(

        String exchange,

        String token

    ) {

        return exchange + ":" + token;
    }


    private Instant parseTimestamp(String value) {

        if (value == null || value.isBlank()) {

            throw new IllegalArgumentException(
                "Exchange trade timestamp missing"
            );
        }

        String timestamp = value.trim();

        try {

            return Instant.parse(timestamp);

        } catch (DateTimeParseException ignored) {}

        try {

            return OffsetDateTime.parse(timestamp)
                .toInstant();

        } catch (DateTimeParseException ignored) {}

        for (DateTimeFormatter formatter :
            TIMESTAMP_FORMATS) {

            try {

                return LocalDateTime
                    .parse(timestamp, formatter)
                    .atZone(
                        PaperTradingConfig.MARKET_ZONE
                    )
                    .toInstant();

            } catch (DateTimeParseException ignored) {}
        }

        throw new IllegalArgumentException(
            "Unsupported exchange timestamp format"
        );
    }
}