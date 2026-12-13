package com.tradex.exchange.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.admin.dto.AdminSystemHealthResponse;
import com.tradex.exchange.admin.service.AdminSystemHealthService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/admin/system")
@RequiredArgsConstructor
public class AdminSystemController {

    private final AdminSystemHealthService systemHealthService;


    @GetMapping("/health")
    public AdminSystemHealthResponse getSystemHealth() {

        return systemHealthService.getSystemHealth();

    }

}