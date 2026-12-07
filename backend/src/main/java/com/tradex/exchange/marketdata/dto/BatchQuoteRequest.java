package com.tradex.exchange.marketdata.dto;

import java.util.List;

public record BatchQuoteRequest(

    List<String> symbols

) {}