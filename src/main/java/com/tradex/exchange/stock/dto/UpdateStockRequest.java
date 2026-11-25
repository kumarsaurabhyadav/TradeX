package com.tradex.exchange.stock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateStockRequest(

    @NotBlank(message = "Company name is required")
    @Size(max = 150)
    String companyName

) {}