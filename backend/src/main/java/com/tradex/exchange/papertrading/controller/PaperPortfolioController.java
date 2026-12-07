package com.tradex.exchange.papertrading.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperHoldingResponse;
import com.tradex.exchange.papertrading.dto
    .PaperPortfolioSummaryResponse;
import com.tradex.exchange.papertrading.service
    .PaperPortfolioValuationService;
import com.tradex.exchange.papertrading.service
    .PaperTradeHistoryService;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/paper-portfolio")
@RequiredArgsConstructor
public class PaperPortfolioController {

    private static final BigDecimal ZERO =
        BigDecimal.ZERO.setScale(2);

    private final PaperPortfolioValuationService
        portfolioValuationService;

    private final PaperTradeHistoryService
        paperTradeHistoryService;

    private final UserRepository userRepository;


    // ==========================================
    // GET MY HOLDINGS
    // ==========================================

    @GetMapping("/holdings")
    public List<PaperHoldingResponse> getMyHoldings(

        Authentication authentication

    ) {

        Long userId = getUserId(authentication);

        return portfolioValuationService
            .getHoldings(userId);
    }


    // ==========================================
    // GET PORTFOLIO SUMMARY
    // ==========================================

    @GetMapping("/summary")
    public PaperPortfolioSummaryResponse getSummary(

        Authentication authentication

    ) {

        Long userId = getUserId(authentication);

        List<PaperHoldingResponse> holdings =
            portfolioValuationService.getHoldings(userId);


        BigDecimal totalInvestedValue = ZERO;

        BigDecimal totalCurrentValue = ZERO;

        BigDecimal totalUnrealizedPnl = ZERO;

        int valuedHoldings = 0;

        int staleHoldings = 0;

        int unavailableHoldings = 0;


        for (PaperHoldingResponse holding : holdings) {

            totalInvestedValue =
                totalInvestedValue.add(
                    holding.investedValue()
                );

            if (!holding.valuationAvailable()) {

                unavailableHoldings++;

                continue;
            }

            valuedHoldings++;

            if (holding.staleQuote()) {
                staleHoldings++;
            }

            totalCurrentValue =
                totalCurrentValue.add(
                    holding.currentValue()
                );

            totalUnrealizedPnl =
                totalUnrealizedPnl.add(
                    holding.unrealizedPnl()
                );
        }


        BigDecimal totalRealizedPnl =
            paperTradeHistoryService
                .getTotalRealizedPnl(userId);


        boolean valuationComplete =
            unavailableHoldings == 0;


        BigDecimal totalPnl = null;

        BigDecimal returnPercentage = null;


        if (valuationComplete) {

            totalPnl = totalRealizedPnl.add(
                totalUnrealizedPnl
            );

            if (totalInvestedValue.signum() > 0) {

                returnPercentage = totalUnrealizedPnl

                    .multiply(
                        BigDecimal.valueOf(100)
                    )

                    .divide(
                        totalInvestedValue,
                        2,
                        RoundingMode.HALF_UP
                    );
            }

        } else {

            totalCurrentValue = null;

            totalUnrealizedPnl = null;
        }


        return new PaperPortfolioSummaryResponse(

            holdings.size(),

            valuedHoldings,

            unavailableHoldings,

            staleHoldings,

            totalInvestedValue,

            totalCurrentValue,

            totalUnrealizedPnl,

            totalRealizedPnl,

            totalPnl,

            returnPercentage,

            valuationComplete,

            staleHoldings > 0,

            Instant.now(),

            holdings
        );
    }


    // ==========================================
    // AUTHENTICATED USER
    // ==========================================

    private Long getUserId(
        Authentication authentication
    ) {

        if (
            authentication == null ||
            !authentication.isAuthenticated()
        ) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        return userRepository

            .findByEmail(authentication.getName())

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            )

            .getId();
    }
}