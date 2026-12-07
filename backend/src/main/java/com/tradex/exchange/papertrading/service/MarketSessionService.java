package com.tradex.exchange.papertrading.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.config.PaperTradingConfig;

@Service
public class MarketSessionService {

    public boolean isMarketOpen() {

        return isMarketOpen(Instant.now());
    }

    public boolean isMarketOpen(Instant instant) {

        ZonedDateTime marketTime =
            instant.atZone(PaperTradingConfig.MARKET_ZONE);

        DayOfWeek day = marketTime.getDayOfWeek();

        if (day == DayOfWeek.SATURDAY ||
            day == DayOfWeek.SUNDAY) {

            return false;
        }

        LocalTime time = marketTime.toLocalTime();

        return !time.isBefore(
                    PaperTradingConfig.MARKET_OPEN
                )
                && time.isBefore(
                    PaperTradingConfig.MARKET_CLOSE
                );
    }

    public void validateMarketSession() {

        if (!isMarketOpen()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Market trading session is closed"
            );
        }
    }
}