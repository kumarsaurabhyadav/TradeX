package com.tradex.exchange.marketdata.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tradex.exchange.marketdata.dto.AngelOneSession;
import com.tradex.exchange.marketdata.dto.BatchQuoteRequest;
import com.tradex.exchange.marketdata.dto.BatchQuoteResponse;
import com.tradex.exchange.marketdata.dto.InstrumentSearchResponse;
import com.tradex.exchange.marketdata.dto.LiveStockPriceResponse;
import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.marketdata.service.AngelOneAuthService;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.marketdata.service.InstrumentService;
import com.tradex.exchange.marketdata.service.MarketDataService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/marketdata")
@RequiredArgsConstructor
public class MarketDataController {

    private final AngelOneAuthService authService;

    private final MarketDataService marketDataService;

    private final InstrumentService instrumentService;

    private final BatchMarketQuoteService batchMarketQuoteService;


    // ==========================================
    // ANGEL ONE CONNECTION
    // ==========================================

    @PostMapping("/angelone/connect")
    public Map<String, Object> connect() {

        AngelOneSession session = authService.login();

        return Map.of(

            "connected", true,

            "provider", "Angel One",

            "authenticatedAt", session.authenticatedAt()
        );
    }


    // ==========================================
    // SEARCH INSTRUMENTS
    // ==========================================

    @GetMapping("/instruments")
    public InstrumentSearchResponse searchInstruments(

        @RequestParam(defaultValue = "")
        String search,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "20")
        int size

    ) {

        return instrumentService.searchInstruments(
            search,
            page,
            size
        );
    }


    // ==========================================
    // RESOLVE INSTRUMENT
    // ==========================================

    @GetMapping("/instruments/{symbol}")
    public InstrumentMaster getInstrument(

        @PathVariable String symbol

    ) {

        return instrumentService.resolve(symbol);
    }


    // ==========================================
    // REFRESH INSTRUMENT MASTER
    // ==========================================

    @PostMapping("/instruments/refresh")
    public Map<String, Object> refreshInstruments() {

        int count =
            instrumentService.refreshInstruments();

        return Map.of(

            "success", true,

            "instrumentCount", count
        );
    }


    // ==========================================
    // INSTRUMENT COUNT
    // ==========================================

    @GetMapping("/instruments/count")
    public Map<String, Object> getInstrumentCount() {

        return Map.of(

            "instrumentCount",

            instrumentService.getInstrumentCount()
        );
    }


    // ==========================================
    // MARKET QUOTE
    // ==========================================

    @GetMapping("/quote/{symbol}")
    public LiveStockPriceResponse getQuote(

        @PathVariable String symbol

    ) {

        return marketDataService.getQuote(symbol);
    }

    // ==========================================
// BATCH MARKET QUOTES
// ==========================================

@PostMapping("/quotes/batch")
public BatchQuoteResponse getBatchQuotes(

    @RequestBody BatchQuoteRequest request

) {

    return batchMarketQuoteService.getQuotes(

        request.symbols()
    );
}


    // ==========================================
    // LIVE MARKET PRICE
    // ==========================================

    @GetMapping("/ltp")
    public LiveStockPriceResponse getLivePrice(

        @RequestParam String exchange,

        @RequestParam String tradingSymbol,

        @RequestParam String symbolToken

    ) {

        return marketDataService.getLivePrice(

            exchange,

            tradingSymbol,

            symbolToken
        );
    }
}