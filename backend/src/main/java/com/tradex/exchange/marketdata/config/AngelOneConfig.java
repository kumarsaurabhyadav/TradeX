package com.tradex.exchange.marketdata.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import lombok.Getter;

@Getter
@Configuration
public class AngelOneConfig {

    @Value("${angelone.api-key}")
    private String apiKey;

    @Value("${angelone.client-code}")
    private String clientCode;

    @Value("${angelone.pin}")
    private String pin;

    @Value("${angelone.totp-secret}")
    private String totpSecret;

    @Value("${angelone.base-url}")
    private String baseUrl;

    @Value("${angelone.local-ip}")
    private String localIp;

    @Value("${angelone.public-ip}")
    private String publicIp;

    @Value("${angelone.mac-address}")
    private String macAddress;

    @Value("${angelone.instrument-master-url}")
    private String instrumentMasterUrl;

    @Value("${angelone.websocket-url}")
    private String websocketUrl;
}