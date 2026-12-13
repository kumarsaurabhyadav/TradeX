package com.tradex.exchange.admin.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminPaperOrderResponse;
import com.tradex.exchange.admin.dto.AdminPaperTradeResponse;
import com.tradex.exchange.admin.service.AdminTradingService;
import com.tradex.exchange.papertrading.model.PaperOrderSide;
import com.tradex.exchange.papertrading.model.PaperOrderStatus;
import com.tradex.exchange.papertrading.model.PaperOrderType;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminTradingController {

    private final AdminTradingService tradingService;


    // ==========================================
    // ALL PAPER ORDERS
    // ==========================================

    @GetMapping("/orders")
    public Page<AdminPaperOrderResponse> getOrders(

        @RequestParam(required = false)
        Long userId,

        @RequestParam(required = false)
        Long stockId,

        @RequestParam(required = false)
        PaperOrderStatus status,

        @RequestParam(required = false)
        PaperOrderSide side,

        @RequestParam(required = false)
        PaperOrderType orderType,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return tradingService.getOrders(

            userId,
            stockId,
            status,
            side,
            orderType,
            page,
            size

        );

    }


    // ==========================================
    // ORDER DETAILS
    // ==========================================

    @GetMapping("/orders/{orderId}")
    public AdminPaperOrderResponse getOrderById(

        @PathVariable Long orderId

    ) {

        return tradingService.getOrderById(orderId);

    }


    // ==========================================
    // ALL PAPER TRADES
    // ==========================================

    @GetMapping("/trades")
    public Page<AdminPaperTradeResponse> getTrades(

        @RequestParam(required = false)
        Long userId,

        @RequestParam(required = false)
        Long stockId,

        @RequestParam(required = false)
        PaperOrderSide side,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return tradingService.getTrades(

            userId,
            stockId,
            side,
            page,
            size

        );

    }


    // ==========================================
    // TRADE DETAILS
    // ==========================================

    @GetMapping("/trades/{tradeId}")
    public AdminPaperTradeResponse getTradeById(

        @PathVariable Long tradeId

    ) {

        return tradingService.getTradeById(tradeId);

    }

}