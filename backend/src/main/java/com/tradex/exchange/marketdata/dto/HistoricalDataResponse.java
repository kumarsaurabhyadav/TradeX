package com.tradex.exchange.marketdata.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import com.tradex.exchange.marketdata.model.CandleInterval;

public record HistoricalDataResponse(

    String exchange,

    String tradingSymbol,

    String symbolToken,

    CandleInterval interval,

    LocalDateTime from,

    LocalDateTime to,

    int candleCount,

    List<HistoricalCandle> candles,

    boolean stale,

    Instant fetchedAt

) {

    // ==========================================
    // CANONICAL CONSTRUCTOR
    // ==========================================

    public HistoricalDataResponse {

        candles = List.copyOf(candles);
    }


    // ==========================================
    // BACKWARD-COMPATIBLE CONSTRUCTOR
    // ==========================================

    public HistoricalDataResponse(

        String exchange,

        String tradingSymbol,

        String symbolToken,

        CandleInterval interval,

        LocalDateTime from,

        LocalDateTime to,

        int candleCount,

        List<HistoricalCandle> candles

    ) {

        this(

            exchange,

            tradingSymbol,

            symbolToken,

            interval,

            from,

            to,

            candleCount,

            candles,

            false,

            Instant.now()
        );
    }


    // ==========================================
    // CREATE STALE RESPONSE
    // ==========================================

    public HistoricalDataResponse asStale() {

        return new HistoricalDataResponse(

            exchange,

            tradingSymbol,

            symbolToken,

            interval,

            from,

            to,

            candleCount,

            candles,

            true,

            fetchedAt
        );
    }
}