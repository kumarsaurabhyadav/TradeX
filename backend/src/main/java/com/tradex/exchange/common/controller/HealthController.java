package com.tradex.exchange.common.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.common.service.HealthService;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final HealthService healthService;
    
    // Constructor Dependency Injection
    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping("/health")
    public Map<String, String> getHealthStatus() {
        return healthService.getHealth();
    }

    @GetMapping("/info")
    public Map<String, String> infoCheck() {
        return healthService.getInfo();
    }
}