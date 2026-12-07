package com.tradex.exchange.auth.dto;

import com.tradex.exchange.user.model.UserRole;

public record AuthResponse(

    Long userId,
    String fullName,
    String email,
    UserRole role,
    String accessToken,
    String tokenType,
    long expiresIn

) {}