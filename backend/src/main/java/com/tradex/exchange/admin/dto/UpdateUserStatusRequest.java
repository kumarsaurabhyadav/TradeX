package com.tradex.exchange.admin.dto;

import com.tradex.exchange.user.model.UserStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUserStatusRequest(

    @NotNull(message = "User status is required")
    UserStatus status,

    @NotBlank(message = "Reason is required")
    @Size(
        min = 5,
        max = 500,
        message = "Reason must contain 5 to 500 characters"
    )
    String reason

) {}