package com.tradex.exchange.admin.dto;

import java.time.Instant;
import java.util.Map;

public record AdminMarketStatusResponse(

    String provider,

    boolean connected,

    boolean running,

    Map<String, Object> connectionStatus,

    Map<String, Object> subscriptionManagement,

    Instant checkedAt

) {}