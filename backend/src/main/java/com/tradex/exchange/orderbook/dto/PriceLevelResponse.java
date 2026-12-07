package com.tradex.exchange.orderbook.dto;

import java.math.BigDecimal;

public record PriceLevelResponse(

    BigDecimal price,

    long totalQuantity,

    int orderCount

) {}