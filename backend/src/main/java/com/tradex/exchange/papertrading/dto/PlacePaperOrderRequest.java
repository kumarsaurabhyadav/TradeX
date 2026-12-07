package com.tradex.exchange.papertrading.dto;

import java.math.BigDecimal;

import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderType;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PlacePaperOrderRequest(

    @NotBlank
    @Size(max = 100)
    String clientOrderId,

    @NotBlank
    @Size(max = 20)
    @Pattern(regexp = "^[A-Za-z0-9&-]+$")
    String symbol,

    @NotNull
    PaperOrderSide side,

    @NotNull
    PaperOrderType orderType,

    @Positive
    @Digits(integer = 17, fraction = 2)
    BigDecimal limitPrice,

    @NotNull
    @Positive
    @Max(100000)
    Long quantity

) {}