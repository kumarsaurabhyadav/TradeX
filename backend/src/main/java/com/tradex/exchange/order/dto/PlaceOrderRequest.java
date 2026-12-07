package com.tradex.exchange.order.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

import com.tradex.exchange.order.model.OrderSide;
import com.tradex.exchange.order.model.OrderType;

public record PlaceOrderRequest(

    @NotBlank(message = "Client order ID is required")
    @Size(
        max = 100,
        message = "Client order ID cannot exceed 100 characters"
    )
    String clientOrderId,

    @NotBlank(message = "Stock symbol is required")
    @Size(max = 20)
    String symbol,

    @NotNull(message = "Order side is required")
    OrderSide side,

    @NotNull(message = "Order type is required")
    OrderType orderType,

    @NotNull(message = "Price is required")
    @DecimalMin(
        value = "0.01",
        message = "Price must be greater than zero"
    )
    @Digits(
        integer = 15,
        fraction = 2,
        message = "Invalid price precision"
    )
    BigDecimal price,

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be greater than zero")
    Long quantity

) {}