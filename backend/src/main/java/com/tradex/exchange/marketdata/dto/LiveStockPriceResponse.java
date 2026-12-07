package com.tradex.exchange.marketdata.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record LiveStockPriceResponse(

    String exchange,

    String tradingSymbol,

    String symbolToken,

    BigDecimal open,

    BigDecimal high,

    BigDecimal low,

    BigDecimal close,

    BigDecimal ltp,

    Instant fetchedAt,

    boolean stale

) {

    public LiveStockPriceResponse(

        String exchange,

        String tradingSymbol,

        String symbolToken,

        BigDecimal open,

        BigDecimal high,

        BigDecimal low,

        BigDecimal close,

        BigDecimal ltp,

        Instant fetchedAt

    ) {

        this(

            exchange,

            tradingSymbol,

            symbolToken,

            open,

            high,

            low,

            close,

            ltp,

            fetchedAt,

            false
        );
    }
}