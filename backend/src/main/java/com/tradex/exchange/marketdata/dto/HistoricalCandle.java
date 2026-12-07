package com.tradex.exchange.marketdata.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record HistoricalCandle(

    OffsetDateTime timestamp,

    BigDecimal open,

    BigDecimal high,

    BigDecimal low,

    BigDecimal close,

    long volume

) {}