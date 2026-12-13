package com.tradex.exchange.admin.dto;

import java.time.Instant;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;


public record AdminUserResponse(

    Long userId,

    String fullName,

    String email,

    UserRole role,

    UserStatus status,

    Instant createdAt,

    Instant updatedAt

) {

    public static AdminUserResponse from(User user) {

        return new AdminUserResponse(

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