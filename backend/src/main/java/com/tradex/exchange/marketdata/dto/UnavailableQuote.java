package com.tradex.exchange.marketdata.dto;

public record UnavailableQuote(

    String exchange,

    String tradingSymbol,

    String symbolToken,

    String reason

) {}