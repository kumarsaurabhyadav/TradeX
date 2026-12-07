package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperOrder;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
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
            "Market timestamp"
        );

        validateTimestamp(
            quote.receivedAt(),
            now,
            "Quote reception timestamp"
        );

        if (quote.marketTimestamp()
                .isAfter(quote.receivedAt())) {

            throw unavailable(
                "Invalid market quote timestamp sequence"
            );
        }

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
        String field
    ) {

        if (timestamp == null) {

            throw unavailable(
                field + " is missing"
            );
        }

        if (timestamp.isAfter(now)) {

            throw unavailable(
                field + " is in the future"
            );
        }

        Duration age = Duration.between(
            timestamp,
            now
        );

        if (age.compareTo(
                PaperTradingConfig.MAX_QUOTE_AGE
            ) > 0) {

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

        return new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            message
        );
    }
}