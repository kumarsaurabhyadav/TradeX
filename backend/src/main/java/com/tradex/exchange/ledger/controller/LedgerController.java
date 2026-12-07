package com.tradex.exchange.ledger.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.ledger.dto.LedgerResponse;
import com.tradex.exchange.ledger.model.AccountType;
import com.tradex.exchange.ledger.service.LedgerService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import com.tradex.exchange.wallet.model.Wallet;
import com.tradex.exchange.wallet.repository.WalletRepository;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    private final UserRepository userRepository;

    private final WalletRepository walletRepository;

    public LedgerController(

        LedgerService ledgerService,

        UserRepository userRepository,

        WalletRepository walletRepository

    ) {

        this.ledgerService = ledgerService;

        this.userRepository = userRepository;

        this.walletRepository = walletRepository;
    }

    @GetMapping("/transactions")
    public Page<LedgerResponse> getTransactions(

        Authentication authentication,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );
        }

        Wallet wallet = getCurrentWallet(authentication);

        PageRequest pageable = PageRequest.of(

            page,

            size,

            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );

        return ledgerService.getWalletHistory(

            wallet.getId(),

            pageable
        );
    }

    @GetMapping("/reconcile")
    @Transactional(
        readOnly = true,
        isolation =
            org.springframework.transaction.annotation
                .Isolation.REPEATABLE_READ
    )
    public Map<String, Object> reconcile(

        Authentication authentication

    ) {

        Wallet wallet = getCurrentWallet(authentication);

        BigDecimal ledgerAvailableBalance =
            ledgerService.getAccountBalance(

                wallet.getId(),

                AccountType.AVAILABLE_FUNDS
            );

        BigDecimal ledgerLockedBalance =
            ledgerService.getAccountBalance(

                wallet.getId(),

                AccountType.LOCKED_FUNDS
            );

        boolean availableMatched =
            wallet.getAvailableBalance()
                .compareTo(ledgerAvailableBalance) == 0;

        boolean lockedMatched =
            wallet.getLockedBalance()
                .compareTo(ledgerLockedBalance) == 0;

        return Map.of(

            "walletId", wallet.getId(),

            "walletAvailableBalance",
            wallet.getAvailableBalance(),

            "ledgerAvailableBalance",
            ledgerAvailableBalance,

            "walletLockedBalance",
            wallet.getLockedBalance(),

            "ledgerLockedBalance",
            ledgerLockedBalance,

            "reconciled",
            availableMatched && lockedMatched
        );
    }

    private Wallet getCurrentWallet(
        Authentication authentication
    ) {

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                    )
                );

        return walletRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Wallet not found"
                    )
                );
    }
}