package com.tradex.exchange.papertrading.config;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

import org.springframework.stereotype.Component;

@Component
public class PaperTradingConfig {

    public static final ZoneId MARKET_ZONE =
        ZoneId.of("Asia/Kolkata");

    public static final LocalTime MARKET_OPEN =
        LocalTime.of(9, 15);

    public static final LocalTime MARKET_CLOSE =
        LocalTime.of(15, 30);

    public static final Duration MAX_QUOTE_AGE =
        Duration.ofSeconds(15);

    public static final long MAX_ORDER_QUANTITY =
        100_000L;

    public static final int PRICE_SCALE = 2;

    public static final int MONEY_SCALE = 2;

    public static final int MAX_CLIENT_ORDER_ID_LENGTH = 100;

    public static final int MAX_SYMBOL_LENGTH = 20;

    public static final int EXECUTION_BATCH_SIZE = 100;

}