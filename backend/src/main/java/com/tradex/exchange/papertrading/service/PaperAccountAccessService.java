package com.tradex.exchange.papertrading.service;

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
public class PaperAccountAccessService {

    private final UserRepository userRepository;


    public void requireActiveTrader(Long userId) {

        User user = userRepository.findById(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            );

        validateActiveTrader(user);

    }


    public void requireActiveTraderForUpdate(Long userId) {

        User user = userRepository.findByIdForUpdate(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            );

        validateActiveTrader(user);

    }


    public void lockUserForUpdate(Long userId) {

        userRepository.findByIdForUpdate(userId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            );

    }


    private void validateActiveTrader(User user) {

        if (
            user.getRole() != UserRole.TRADER ||
            user.getStatus() != UserStatus.ACTIVE
        ) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Trading account is not active"
            );
        }

    }

}
