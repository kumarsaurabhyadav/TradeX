package com.tradex.exchange.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterStockRequest(

    @NotBlank(message = "Stock symbol is required")
    @Size(
        max = 20,
        message = "Stock symbol exceeds maximum length"
    )
    String symbol,

    @NotBlank(message = "Reason is required")
    @Size(
        min = 5,
        max = 500,
        message = "Reason must contain 5 to 500 characters"
    )
    String reason

) {}
