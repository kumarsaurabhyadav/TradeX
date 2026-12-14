package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.exception
    .PaperQuoteUnavailableException;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaperExecutionQuoteValidationService {

    private final MarketSessionService marketSessionService;

    private final PaperOrderValidationService validationService;


    // ==========================================
    // VALIDATE QUOTE
    // ==========================================

    public BigDecimal validateQuote(
        Stock stock,
        PaperExecutionQuote quote
    ) {

        return validateQuote(
            stock,
            quote,
            Instant.now()
        );
    }


    public BigDecimal validateQuote(
        Stock stock,
        PaperExecutionQuote quote,
        Instant now
    ) {

        validationService.validateInstrument(stock);

        if (!marketSessionService.isMarketOpen(now)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market trading session is closed"
            );
        }

        if (quote == null) {

            throw unavailable(
                "Market quote is unavailable"
            );
        }

        if (quote.stale()) {

            throw unavailable(
                "Stale market quote cannot be used for execution"
            );
        }

        validateIdentity(stock, quote);

        if (quote.source() == null) {

            throw unavailable(
                "Market quote source is missing"
            );
        }

        validateTimestamp(
            quote.marketTimestamp(),
            now,
            "Market timestamp",
            stock,
            quote.source()
        );

        validateTimestamp(
            quote.receivedAt(),
            now,
            "Quote reception timestamp",
            stock,
            quote.source()
        );

        if (quote.marketTimestamp()
                .isAfter(quote.receivedAt())) {

            throw unavailable(
                "Invalid market quote timestamp sequence"
            );
        }

        log.info(
            "Execution quote validated: symbol={}, token={}, source={}, "
                + "marketTimestamp={}, receivedAt={}, now={}, "
                + "ageMs={}, maxAgeMs={}",
            stock.getSymbol(),
            stock.getSymbolToken(),
            quote.source(),
            quote.marketTimestamp(),
            quote.receivedAt(),
            now,
            Duration.between(
                quote.marketTimestamp(),
                now
            ).toMillis(),
            PaperTradingConfig.MAX_QUOTE_AGE.toMillis()
        );

        try {

            return validationService.validatePrice(
                quote.price()
            );

        } catch (ResponseStatusException exception) {

            throw unavailable(
                "Invalid market execution price"
            );
        }
    }


    // ==========================================
    // VALIDATE INSTRUMENT IDENTITY
    // ==========================================

    private void validateIdentity(
        Stock stock,
        PaperExecutionQuote quote
    ) {

        if (stock.getId() == null ||
            stock.getExchange() == null ||
            stock.getSymbolToken() == null ||

            !Objects.equals(
                stock.getId(),
                quote.stockId()
            ) ||

            !Objects.equals(
                stock.getExchange(),
                quote.exchange()
            ) ||

            !Objects.equals(
                stock.getSymbolToken(),
                quote.symbolToken()
            )) {

            throw unavailable(
                "Market quote instrument identity mismatch"
            );
        }
    }


    // ==========================================
    // VALIDATE QUOTE FRESHNESS
    // ==========================================

    private void validateTimestamp(
        Instant timestamp,
        Instant now,
        String field,
        Stock stock,
        Object source
    ) {

        if (timestamp == null) {

            throw unavailable(
                field + " is missing"
            );
        }

        if (timestamp.isAfter(now)) {

            log.warn(
                "Execution quote timestamp is in the future: "
                    + "symbol={}, token={}, source={}, field={}, "
                    + "timestamp={}, now={}",
                stock.getSymbol(),
                stock.getSymbolToken(),
                source,
                field,
                timestamp,
                now
            );

            throw unavailable(
                field + " is in the future"
            );
        }

        Duration age = Duration.between(
            timestamp,
            now
        );

        log.debug(
            "Execution quote timestamp: symbol={}, token={}, source={}, "
                + "field={}, timestamp={}, now={}, ageMs={}, maxAgeMs={}",
            stock.getSymbol(),
            stock.getSymbolToken(),
            source,
            field,
            timestamp,
            now,
            age.toMillis(),
            PaperTradingConfig.MAX_QUOTE_AGE.toMillis()
        );

        if (age.compareTo(
                PaperTradingConfig.MAX_QUOTE_AGE
            ) > 0) {

            log.warn(
                "Execution quote timestamp exceeded maximum age: "
                    + "symbol={}, token={}, source={}, field={}, timestamp={}, "
                    + "now={}, ageMs={}, maxAgeMs={}",
                stock.getSymbol(),
                stock.getSymbolToken(),
                source,
                field,
                timestamp,
                now,
                age.toMillis(),
                PaperTradingConfig.MAX_QUOTE_AGE.toMillis()
            );

            throw unavailable(
                field + " exceeds maximum allowed age"
            );
        }
    }


    // ==========================================
    // LIMIT ORDER ELIGIBILITY
    // ==========================================

    public boolean isLimitOrderEligible(
        PaperOrder order,
        BigDecimal executionPrice
    ) {

        if (order == null ||
            !order.isLimitOrder() ||
            !order.isOpen()) {

            return false;
        }

        if (order.getLimitPrice() == null) {

            return false;
        }

        executionPrice =
            validationService.validatePrice(
                executionPrice
            );

        if (order.isBuyOrder()) {

            return executionPrice.compareTo(
                order.getLimitPrice()
            ) <= 0;
        }

        if (order.isSellOrder()) {

            return executionPrice.compareTo(
                order.getLimitPrice()
            ) >= 0;
        }

        return false;
    }


    private ResponseStatusException unavailable(
        String message
    ) {

        return new PaperQuoteUnavailableException(message);
    }
}