package com.tradex.exchange.common.service;

import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class HealthService {

    public Map<String, String> getHealth() {

        return Map.of(
            "application", "TradeX",
            "status", "UP",
            "version", "1.0.0",
            "message", "TradeX Exchange is running"
        );
    }

    public Map<String, String> getInfo(){
        return Map.of(
            "application", "TradeX",
            "description", "High-Performance Stock Exchange",
            "engine", "Price-Time Priority Matching Engine",
            "environment", "Development",
            "tradingMode", "Simulation"
        );
    }
}