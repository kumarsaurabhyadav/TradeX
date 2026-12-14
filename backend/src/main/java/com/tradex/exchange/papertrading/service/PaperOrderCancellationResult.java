package com.tradex.exchange.papertrading.service;

import com.tradex.exchange.papertrading.dto.PaperOrderResponse;

public record PaperOrderCancellationResult(

    PaperOrderResponse response,

    boolean changed

) {}
