package com.tradex.exchange.trade.controller;

import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.trade.dto.MyTradeResponse;
import com.tradex.exchange.trade.dto.MarketTradeResponse;
import com.tradex.exchange.trade.service.TradeHistoryService;

import com.tradex.exchange.user.repository.UserRepository;

@RestController
@RequestMapping("/api/v1/trades")
@RequiredArgsConstructor
public class TradeController {

    private final TradeHistoryService tradeHistoryService;

    private final UserRepository userRepository;


    @GetMapping("/me")
    public Page<MyTradeResponse> getMyTrades(

        Authentication authentication,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return tradeHistoryService.getMyTrades(

            getUserId(authentication),

            createPageRequest(page, size)
        );
    }


    @GetMapping("/{tradeId}")
    public MyTradeResponse getTradeById(

        Authentication authentication,

        @PathVariable Long tradeId

    ) {

        return tradeHistoryService.getTradeById(

            getUserId(authentication),

            tradeId
        );
    }


    @GetMapping("/order/{orderId}")
    public List<MyTradeResponse> getOrderTrades(

        Authentication authentication,

        @PathVariable Long orderId

    ) {

        return tradeHistoryService.getOrderTrades(

            getUserId(authentication),

            orderId
        );
    }


    @GetMapping("/market/{symbol}")
    public Page<MarketTradeResponse> getMarketTrades(

        @PathVariable String symbol,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return tradeHistoryService.getMarketTrades(

            symbol,

            createPageRequest(page, size)
        );
    }


    private Long getUserId(
        Authentication authentication
    ) {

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

        if (
            page < 0 ||
            size < 1 ||
            size > 100
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters"
            );
        }

        return PageRequest.of(page, size);
    }
}