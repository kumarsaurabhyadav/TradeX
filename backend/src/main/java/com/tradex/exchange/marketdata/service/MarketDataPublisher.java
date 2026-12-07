package com.tradex.exchange.marketdata.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.model.MarketTick;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class MarketDataPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publishTick(MarketTick tick) {

        String destination =

            "/topic/marketdata/"

            + tick.exchange()

            + "/"

            + tick.symbolToken();

        try {

            messagingTemplate.convertAndSend(

                destination,

                tick
            );

        } catch (RuntimeException exception) {

            log.warn(

                "Unable to broadcast market tick for {}:{}",

                tick.exchange(),

                tick.symbolToken()
            );
        }
    }
}