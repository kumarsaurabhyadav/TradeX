package com.tradex.exchange.auth.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100)
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    @Size(max = 255)
    String email,

    @NotBlank(message = "Password is required")
    @Size(
        min = 8,
        max = 64,
        message = "Password must contain 8 to 64 characters"
    )
    String password

) {}