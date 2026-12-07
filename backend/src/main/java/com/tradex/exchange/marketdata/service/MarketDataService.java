package com.tradex.exchange.marketdata.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.dto.BatchQuoteResponse;
import com.tradex.exchange.marketdata.dto.LiveStockPriceResponse;
import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.model.InstrumentMaster;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MarketDataService {

    private final BatchMarketQuoteService batchMarketQuoteService;

    private final InstrumentService instrumentService;


    public LiveStockPriceResponse getQuote(String symbol) {

        InstrumentMaster instrument =
            instrumentService.resolve(symbol);

        return fetchQuote(instrument);
    }


    public LiveStockPriceResponse getLivePrice(

        String exchange,

        String tradingSymbol,

        String symbolToken

    ) {

        InstrumentMaster instrument =
            instrumentService.resolve(tradingSymbol);

        if (

            !instrument.exchange().equalsIgnoreCase(exchange) ||

            !instrument.token().equals(symbolToken)

        ) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Instrument exchange or token mismatch"
            );
        }

        return fetchQuote(instrument);
    }


    private LiveStockPriceResponse fetchQuote(

        InstrumentMaster instrument

    ) {

        BatchQuoteResponse response =
            batchMarketQuoteService.getQuotes(

                List.of(instrument.symbol())
            );


        MarketQuoteResponse quote = response.quotes()

            .stream()

            .filter(item ->

                instrument.exchange().equals(item.exchange()) &&

                instrument.token().equals(item.symbolToken())
            )

            .findFirst()

            .orElseThrow(() ->

                new ResponseStatusException(

                    HttpStatus.SERVICE_UNAVAILABLE,

                    "Market quote is currently unavailable"
                )
            );


        return new LiveStockPriceResponse(

    quote.exchange(),

    quote.tradingSymbol(),

    quote.symbolToken(),

    quote.open(),

    quote.high(),

    quote.low(),

    quote.close(),

    quote.ltp(),

    quote.fetchedAt(),

    quote.stale()
);
    }
}