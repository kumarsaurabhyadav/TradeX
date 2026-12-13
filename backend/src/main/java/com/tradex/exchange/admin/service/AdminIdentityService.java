package com.tradex.exchange.admin.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserRole;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminIdentityService {

    private final UserRepository userRepository;

    public User requireActiveAdmin(String email) {

        if (email == null || email.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );

        }

        User admin = userRepository.findByEmail(email)

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user not found"
                )
            );

        if (
            admin.getRole() != UserRole.ADMIN ||
            admin.getStatus() != UserStatus.ACTIVE
        ) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Active administrator account required"
            );

        }

        return admin;

    }

}