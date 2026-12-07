package com.tradex.exchange.papertrading.controller;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.dto.PaperTradeResponse;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.service.PaperTradeHistoryService;
import com.tradex.exchange.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/paper-trades")
@RequiredArgsConstructor
public class PaperTradeController {

    private final PaperTradeHistoryService historyService;

    private final UserRepository userRepository;


    // ==========================================
    // GET MY TRADES
    // ==========================================

    @GetMapping
    public Page<PaperTradeResponse> getMyTrades(

        Authentication authentication,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size,

        @RequestParam(required = false)
        PaperOrderSide side

    ) {

        return historyService.getMyTrades(

            getUserId(authentication),

            side,

            createPageRequest(page, size)
        );
    }


    // ==========================================
    // GET INDIVIDUAL TRADE
    // ==========================================

    @GetMapping("/{tradeId}")
    public PaperTradeResponse getTradeById(

        @PathVariable Long tradeId,

        Authentication authentication

    ) {

        return historyService.getTradeById(
            getUserId(authentication),
            tradeId
        );
    }


    // ==========================================
    // GET TRADE BY ORDER
    // ==========================================

    @GetMapping("/order/{orderId}")
    public PaperTradeResponse getTradeByOrderId(

        @PathVariable Long orderId,

        Authentication authentication

    ) {

        return historyService.getTradeByOrderId(
            getUserId(authentication),
            orderId
        );
    }


    // ==========================================
    // TRADE SUMMARY
    // ==========================================

    @GetMapping("/summary")
    public PaperTradeSummary getTradeSummary(

        Authentication authentication

    ) {

        Long userId = getUserId(authentication);

        return new PaperTradeSummary(

            historyService.getTotalTradeCount(userId),

            historyService.getTotalRealizedPnl(userId),

            historyService.getTotalTradedValue(userId)
        );
    }


    public record PaperTradeSummary(

        long totalTrades,

        BigDecimal realizedPnl,

        BigDecimal totalTradedValue

    ) {}


    private Long getUserId(
        Authentication authentication
    ) {

        if (authentication == null ||
            !authentication.isAuthenticated()) {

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


    private PageRequest createPageRequest(

        int page,

        int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );
        }

        return PageRequest.of(page, size);
    }
}