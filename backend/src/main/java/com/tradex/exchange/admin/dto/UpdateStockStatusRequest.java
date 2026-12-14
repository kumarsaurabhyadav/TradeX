package com.tradex.exchange.admin.dto;

import com.tradex.exchange.stock.model.StockStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateStockStatusRequest(

    @NotNull(message = "Stock status is required")
    StockStatus status,

    @NotBlank(message = "Reason is required")
    @Size(
        min = 5,
        max = 500,
        message = "Reason must contain 5 to 500 characters"
    )
    String reason

) {}
