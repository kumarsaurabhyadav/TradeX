package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;


final class PaperQuoteTimestampResolver {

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


    private PaperQuoteTimestampResolver() {
    }


    static Instant resolve(
        String feedTimestamp,
        String tradeTimestamp
    ) {

        String timestamp =
            firstNonBlank(
                feedTimestamp,
                tradeTimestamp
            );

        if (timestamp == null) {

            throw new IllegalArgumentException(
                "Exchange feed/trade timestamp is missing"
            );

        }

        try {

            return Instant.parse(timestamp);

        } catch (DateTimeParseException ignored) {
        }

        try {

            return OffsetDateTime.parse(timestamp)
                .toInstant();

        } catch (DateTimeParseException ignored) {
        }

        for (DateTimeFormatter formatter :
            TIMESTAMP_FORMATS) {

            try {

                return LocalDateTime
                    .parse(timestamp, formatter)
                    .atZone(
                        PaperTradingConfig.MARKET_ZONE
                    )
                    .toInstant();

            } catch (DateTimeParseException ignored) {
            }

        }

        throw new IllegalArgumentException(
            "Unsupported exchange timestamp format"
        );

    }


    private static String firstNonBlank(
        String first,
        String second
    ) {

        if (
            first != null &&
            !first.trim().isBlank()
        ) {

            return first.trim();

        }

        if (
            second != null &&
            !second.trim().isBlank()
        ) {

            return second.trim();

        }

        return null;

    }

}
