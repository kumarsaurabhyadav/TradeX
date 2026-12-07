package com.tradex.exchange.stock.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.stock.dto.MarketInstrumentResponse;
import com.tradex.exchange.stock.service.MarketInstrumentRegistrationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/market-instruments")
public class MarketInstrumentController {

    private final MarketInstrumentRegistrationService
        registrationService;


    // Register or retrieve a market instrument

    @PostMapping("/{symbol}/register")
    public MarketInstrumentResponse registerInstrument(

        @PathVariable String symbol

    ) {

        return MarketInstrumentResponse.from(

            registrationService.registerOrGet(symbol)
        );
    }


    // Retrieve a registered instrument

    @GetMapping("/{symbol}")
    public MarketInstrumentResponse getInstrument(

        @PathVariable String symbol

    ) {

        return MarketInstrumentResponse.from(

            registrationService.getRegisteredInstrument(
                symbol
            )
        );
    }


    // Retrieve all registered instruments

    @GetMapping
    public List<MarketInstrumentResponse> getAllInstruments() {

        return registrationService
            .getRegisteredInstruments()
            .stream()
            .map(MarketInstrumentResponse::from)
            .toList();
    }
}