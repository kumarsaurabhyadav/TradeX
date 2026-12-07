package com.tradex.exchange.wallet.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.dto.WalletResponse;
import com.tradex.exchange.wallet.service.WalletService;

@RestController
@RequestMapping("/api/v1/wallet")
public class WalletController {

    private final WalletService walletService;

    private final UserRepository userRepository;

    public WalletController(
        WalletService walletService,
        UserRepository userRepository
    ) {

        this.walletService = walletService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public WalletResponse getMyWallet(
        Authentication authentication
    ) {

        String email = authentication.getName();

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        return walletService.getWallet(user.getId());
    }
}