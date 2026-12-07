package com.tradex.exchange.marketdata.model;

import java.time.LocalDateTime;

public record HistoricalCacheKey(

    String exchange,

    String symbolToken,

    CandleInterval interval,

    LocalDateTime from,

    LocalDateTime to

) {}