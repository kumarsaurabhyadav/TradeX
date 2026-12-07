package com.tradex.exchange.marketdata.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketTick(

    String exchange,

    String symbolToken,

    BigDecimal lastTradedPrice,

    Instant exchangeTimestamp,

    Instant receivedAt

) {}