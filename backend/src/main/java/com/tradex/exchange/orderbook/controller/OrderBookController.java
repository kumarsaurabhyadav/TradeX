package com.tradex.exchange.orderbook.controller;

import org.springframework.web.bind.annotation.*;

import com.tradex.exchange.orderbook.dto.OrderBookResponse;
import com.tradex.exchange.orderbook.service.OrderBookService;

@RestController
@RequestMapping("/api/v1/orderbook")
public class OrderBookController {

    private final OrderBookService orderBookService;

    public OrderBookController(
        OrderBookService orderBookService
    ) {

        this.orderBookService = orderBookService;
    }

    @GetMapping("/{symbol}")
    public OrderBookResponse getOrderBook(

        @PathVariable String symbol,

        @RequestParam(defaultValue = "10")
        int depth

    ) {

        return orderBookService.getOrderBook(

            symbol,

            depth
        );
    }
}