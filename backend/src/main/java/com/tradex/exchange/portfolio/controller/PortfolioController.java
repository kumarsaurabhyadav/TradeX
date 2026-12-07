package com.tradex.exchange.portfolio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.portfolio.dto.HoldingResponse;
import com.tradex.exchange.portfolio.dto.PortfolioResponse;
import com.tradex.exchange.portfolio.service.PortfolioService;

import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/portfolio")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    private final UserRepository userRepository;


    @GetMapping
    public PortfolioResponse getPortfolio(
        Authentication authentication
    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return portfolioService.getPortfolio(userId);
    }


    @GetMapping("/holdings")
    public List<HoldingResponse> getHoldings(
        Authentication authentication
    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return portfolioService.getHoldings(userId);
    }


    @GetMapping("/holdings/{stockId}")
    public HoldingResponse getHolding(

        @PathVariable Long stockId,

        Authentication authentication

    ) {

        Long userId =
            getAuthenticatedUserId(authentication);

        return portfolioService.getHolding(
            userId,
            stockId
        );
    }


    private Long getAuthenticatedUserId(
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

        return user.getId();
    }
}