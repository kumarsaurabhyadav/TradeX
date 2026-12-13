package com.tradex.exchange.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminMarketStatusResponse;
import com.tradex.exchange.admin.service.AdminMarketService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/market")
@RequiredArgsConstructor
public class AdminMarketController {

    private final AdminMarketService marketService;


    @GetMapping("/status")
    public AdminMarketStatusResponse getMarketStatus() {

        return marketService.getMarketStatus();

    }

}