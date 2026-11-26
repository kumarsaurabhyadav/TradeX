package com.tradex.exchange.user.dto;

import java.time.Instant;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;

public record UserResponse(

    Long id,
    String fullName,
    String email,
    UserRole role,
    UserStatus status,
    Instant createdAt,
    Instant updatedAt

) {

    public static UserResponse from(User user) {

        return new UserResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getStatus(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}