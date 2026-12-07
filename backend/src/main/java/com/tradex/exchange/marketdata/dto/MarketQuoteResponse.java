package com.tradex.exchange.marketdata.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketQuoteResponse(

    String exchange,

    String tradingSymbol,

    String symbolToken,

    BigDecimal open,

    BigDecimal high,

    BigDecimal low,

    BigDecimal close,

    BigDecimal ltp,

    BigDecimal netChange,

    BigDecimal percentChange,

    BigDecimal averagePrice,

    Long tradeVolume,

    String exchangeFeedTime,

    String exchangeTradeTime,

    Instant fetchedAt,

    boolean stale

) {

    public MarketQuoteResponse(

        String exchange,

        String tradingSymbol,

        String symbolToken,

        BigDecimal open,

        BigDecimal high,

        BigDecimal low,

        BigDecimal close,

        BigDecimal ltp,

        BigDecimal netChange,

        BigDecimal percentChange,

        BigDecimal averagePrice,

        Long tradeVolume,

        String exchangeFeedTime,

        String exchangeTradeTime,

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

            netChange,

            percentChange,

            averagePrice,

            tradeVolume,

            exchangeFeedTime,

            exchangeTradeTime,

            fetchedAt,

            false
        );
    }


    public MarketQuoteResponse asStale() {

        if (stale) {
            return this;
        }

        return new MarketQuoteResponse(

            exchange,

            tradingSymbol,

            symbolToken,

            open,

            high,

            low,

            close,

            ltp,

            netChange,

            percentChange,

            averagePrice,

            tradeVolume,

            exchangeFeedTime,

            exchangeTradeTime,

            fetchedAt,

            true
        );
    }
}