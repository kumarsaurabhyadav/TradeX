package com.tradex.exchange.marketdata.controller;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.marketdata.dto.HistoricalDataResponse;
import com.tradex.exchange.marketdata.model.CandleInterval;
import com.tradex.exchange.marketdata.service.HistoricalDataService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/marketdata/history")
@RequiredArgsConstructor
public class HistoricalDataController {

    private final HistoricalDataService historicalDataService;

    @GetMapping("/{symbol}")
    public HistoricalDataResponse getHistoricalData(

        @PathVariable String symbol,

        @RequestParam(
            defaultValue = "FIVE_MINUTE"
        ) CandleInterval interval,

        @RequestParam
        @DateTimeFormat(
            iso = DateTimeFormat.ISO.DATE_TIME
        )
        LocalDateTime from,

        @RequestParam
        @DateTimeFormat(
            iso = DateTimeFormat.ISO.DATE_TIME
        )
        LocalDateTime to

    ) {

        return historicalDataService.getHistoricalData(

            symbol,

            interval,

            from,

            to
        );
    }
}