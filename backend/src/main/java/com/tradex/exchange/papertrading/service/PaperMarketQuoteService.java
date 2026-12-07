package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaperMarketQuoteService {

    private final BatchMarketQuoteService batchMarketQuoteService;

    private final PaperOrderValidationService validationService;

    private final PaperExecutionQuoteValidationService quoteValidationService;

    private final MarketSessionService marketSessionService;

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


    public PaperExecutionQuote getExecutionQuote(Stock stock) {

        validationService.validateInstrument(stock);

        marketSessionService.validateMarketSession();

        var response = batchMarketQuoteService.getQuotes(
            List.of(stock.getSymbol())
        );

        MarketQuoteResponse marketQuote =
            response.quotes()
                .stream()
                .filter(quote ->
                    Objects.equals(
                        stock.getExchange(),
                        quote.exchange()
                    )
                    &&
                    Objects.equals(
                        stock.getSymbolToken(),
                        quote.symbolToken()
                    )
                )
                .findFirst()
                .orElseThrow(() ->
                    unavailable(
                        "Execution quote is unavailable"
                    )
                );

        PaperExecutionQuote executionQuote =
            new PaperExecutionQuote(

                stock.getId(),

                marketQuote.exchange(),

                marketQuote.symbolToken(),

                marketQuote.ltp(),

                PaperQuoteSource.ANGEL_ONE_REST,

                parseMarketTimestamp(
                    marketQuote.exchangeTradeTime()
                ),

                marketQuote.fetchedAt(),

                marketQuote.stale()
            );

        quoteValidationService.validateQuote(
            stock,
            executionQuote
        );

        return executionQuote;
    }


    private Instant parseMarketTimestamp(String value) {

        if (value == null || value.isBlank()) {

            throw unavailable(
                "Exchange trade timestamp is missing"
            );
        }

        String timestamp = value.trim();

        try {

            return Instant.parse(timestamp);

        } catch (DateTimeParseException ignored) {

            // Try provider-specific formats below.
        }

        for (DateTimeFormatter formatter : TIMESTAMP_FORMATS) {

            try {

                return LocalDateTime
                    .parse(timestamp, formatter)
                    .atZone(PaperTradingConfig.MARKET_ZONE)
                    .toInstant();

            } catch (DateTimeParseException ignored) {

                // Try the next supported format.
            }
        }

        throw unavailable(
            "Unsupported exchange trade timestamp format"
        );
    }


    private ResponseStatusException unavailable(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            message
        );
    }
}