package com.tradex.exchange.marketdata.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CandleInterval {

    ONE_MINUTE(30),

    THREE_MINUTE(60),

    FIVE_MINUTE(100),

    TEN_MINUTE(100),

    FIFTEEN_MINUTE(200),

    THIRTY_MINUTE(200),

    ONE_HOUR(400),

    ONE_DAY(2000);

    private final int maxDays;
}