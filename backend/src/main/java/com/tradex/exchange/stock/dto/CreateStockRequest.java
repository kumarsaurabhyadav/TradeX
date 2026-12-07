package com.tradex.exchange.stock.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record CreateStockRequest(

    @NotBlank(message = "Stock symbol is required")
    @Pattern(
        regexp = "^[A-Za-z0-9&-]{1,20}$",
        message = "Invalid stock symbol"
    )
    String symbol,

    @NotBlank(message = "Company name is required")
    @Size(max = 150)
    String companyName,

    @NotNull(message = "Stock price is required")
    @Positive(message = "Stock price must be positive")
    @Digits(integer = 12, fraction = 2)
    BigDecimal currentPrice,

    @Positive(message = "Previous close must be positive")
    @Digits(integer = 12, fraction = 2)
    BigDecimal previousClose

) {}