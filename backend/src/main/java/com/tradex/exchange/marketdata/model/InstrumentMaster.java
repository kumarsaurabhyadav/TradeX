package com.tradex.exchange.marketdata.model;

public record InstrumentMaster(
    String token,
    String symbol,
    String name,
    String exchange
) {}