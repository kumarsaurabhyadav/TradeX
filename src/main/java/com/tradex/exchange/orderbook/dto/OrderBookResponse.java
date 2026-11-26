package com.tradex.exchange.orderbook.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderBookResponse(

    Long stockId,

    String symbol,

    BigDecimal bestBid,

    BigDecimal bestAsk,

    BigDecimal spread,

    int totalBuyOrders,

    int totalSellOrders,

    List<PriceLevelResponse> bids,

    List<PriceLevelResponse> asks,

    Instant timestamp

) {}