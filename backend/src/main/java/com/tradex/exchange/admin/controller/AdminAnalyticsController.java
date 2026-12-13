package com.tradex.exchange.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminAnalyticsResponse;
import com.tradex.exchange.admin.service.AdminAnalyticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@RequiredArgsConstructor
public class AdminAnalyticsController {

    private final AdminAnalyticsService analyticsService;


    @GetMapping("/activity")
    public AdminAnalyticsResponse getAnalytics(

        @RequestParam(defaultValue = "30")
        int days

    ) {

        return analyticsService.getAnalytics(
            days
        );

    }

}