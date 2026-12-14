package com.tradex.exchange.papertrading.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.model.MarketTick;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.marketdata.service.MarketDataCache;
import com.tradex.exchange.papertrading.exception
    .PaperQuoteUnavailableException;
import com.tradex.exchange.papertrading.model.PaperExecutionQuote;
import com.tradex.exchange.papertrading.model.PaperQuoteSource;
import com.tradex.exchange.stock.model.Stock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Service
@RequiredArgsConstructor
@Slf4j
public class PaperExecutionQuoteResolver {

    private final MarketDataCache marketDataCache;

    private final BatchMarketQuoteService batchMarketQuoteService;

    private final PaperExecutionQuoteValidationService
        quoteValidationService;

    private final MarketSessionService marketSessionService;


    public PaperExecutionQuote resolve(Stock stock) {

        marketSessionService.validateMarketSession();

        PaperExecutionQuote websocketQuote =
            resolveWebSocketQuote(stock);

        if (websocketQuote != null) {

            return websocketQuote;

        }

        PaperExecutionQuote restQuote =
            resolveRestQuote(
                stock,
                false
            );

        if (restQuote != null) {

            return restQuote;

        }

        restQuote =
            resolveRestQuote(
                stock,
                true
            );

        if (restQuote != null) {

            return restQuote;

        }

        throw new PaperQuoteUnavailableException(
            "Execution quote is unavailable"
        );

    }


    public Map<Long, PaperExecutionQuote> resolveBatch(
        List<Stock> stocks
    ) {

        if (stocks.isEmpty()) {

            return Map.of();

        }

        Map<Long, PaperExecutionQuote> results =
            new HashMap<>();

        List<Stock> restCandidates =
            new ArrayList<>();

        for (Stock stock : stocks) {

            try {

                PaperExecutionQuote websocketQuote =
                    resolveWebSocketQuote(stock);

                if (websocketQuote != null) {

                    results.put(
                        stock.getId(),
                        websocketQuote
                    );

                } else {

                    restCandidates.add(stock);

                }

            } catch (RuntimeException exception) {

                log.warn(
                    "WebSocket quote unavailable: symbol={}, token={}, error={}",
                    stock.getSymbol(),
                    stock.getSymbolToken(),
                    exception.getMessage()
                );

                restCandidates.add(stock);

            }

        }

        resolveRestBatch(
            restCandidates,
            results,
            false
        );

        List<Stock> refreshCandidates =
            restCandidates.stream()
                .filter(stock ->
                    !results.containsKey(stock.getId())
                )
                .toList();

        resolveRestBatch(
            refreshCandidates,
            results,
            true
        );

        return Map.copyOf(results);

    }


    private PaperExecutionQuote resolveWebSocketQuote(
        Stock stock
    ) {

        var tick =
            marketDataCache.get(
                stock.getExchange(),
                stock.getSymbolToken()
            );

        log.debug(
            "WebSocket quote lookup: symbol={}, token={}, available={}",
            stock.getSymbol(),
            stock.getSymbolToken(),
            tick.isPresent()
        );

        if (tick.isEmpty()) {

            return null;

        }

        MarketTick marketTick = tick.get();

        PaperExecutionQuote quote =
            new PaperExecutionQuote(
                stock.getId(),
                marketTick.exchange(),
                marketTick.symbolToken(),
                marketTick.lastTradedPrice(),
                PaperQuoteSource.ANGEL_ONE_WEBSOCKET,
                marketTick.exchangeTimestamp(),
                marketTick.receivedAt(),
                false
            );

        try {

            quoteValidationService.validateQuote(
                stock,
                quote
            );

            return quote;

        } catch (RuntimeException exception) {

            log.warn(
                "Invalid WebSocket quote: symbol={}, token={}, error={}",
                stock.getSymbol(),
                stock.getSymbolToken(),
                exception.getMessage()
            );

            return null;

        }

    }


    private PaperExecutionQuote resolveRestQuote(
        Stock stock,
        boolean refresh
    ) {

        try {

            var response =
                refresh
                    ? batchMarketQuoteService.refreshQuotes(
                        List.of(stock.getSymbol())
                    )
                    : batchMarketQuoteService.getQuotes(
                        List.of(stock.getSymbol())
                    );

            MarketQuoteResponse marketQuote =
                response.quotes()
                    .stream()
                    .filter(quote ->
                        Objects.equals(
                            stock.getExchange(),
                            quote.exchange()
                        )
                        &&
                        Objects.equals(
                            stock.getSymbolToken(),
                            quote.symbolToken()
                        )
                    )
                    .findFirst()
                    .orElse(null);

            if (marketQuote == null) {

                return null;

            }

            PaperExecutionQuote quote =
                createRestQuote(
                    stock,
                    marketQuote
                );

            quoteValidationService.validateQuote(
                stock,
                quote
            );

            return quote;

        } catch (RuntimeException exception) {

            log.warn(
                "REST quote resolution failed: symbol={}, token={}, "
                    + "refresh={}, error={}",
                stock.getSymbol(),
                stock.getSymbolToken(),
                refresh,
                exception.getMessage()
            );

            return null;

        }

    }


    private void resolveRestBatch(
        List<Stock> stocks,
        Map<Long, PaperExecutionQuote> results,
        boolean refresh
    ) {

        if (stocks.isEmpty()) {

            return;

        }

        try {

            var response =
                refresh
                    ? batchMarketQuoteService.refreshQuotes(
                        stocks.stream()
                            .map(Stock::getSymbol)
                            .toList()
                    )
                    : batchMarketQuoteService.getQuotes(
                        stocks.stream()
                            .map(Stock::getSymbol)
                            .toList()
                    );

            Map<String, Stock> stockMap =
                new HashMap<>();

            for (Stock stock : stocks) {

                stockMap.put(
                    instrumentKey(
                        stock.getExchange(),
                        stock.getSymbolToken()
                    ),
                    stock
                );

            }

            for (MarketQuoteResponse marketQuote :
                response.quotes()) {

                Stock stock =
                    stockMap.get(
                        instrumentKey(
                            marketQuote.exchange(),
                            marketQuote.symbolToken()
                        )
                    );

                if (stock == null) {

                    continue;

                }

                try {

                    PaperExecutionQuote quote =
                        createRestQuote(
                            stock,
                            marketQuote
                        );

                    quoteValidationService.validateQuote(
                        stock,
                        quote
                    );

                    results.put(
                        stock.getId(),
                        quote
                    );

                } catch (RuntimeException exception) {

                    log.warn(
                        "Invalid REST quote: symbol={}, token={}, "
                            + "refresh={}, error={}",
                        stock.getSymbol(),
                        stock.getSymbolToken(),
                        refresh,
                        exception.getMessage()
                    );

                }

            }

        } catch (RuntimeException exception) {

            log.warn(
                "REST quote batch failed: count={}, refresh={}, error={}",
                stocks.size(),
                refresh,
                exception.getMessage()
            );

        }

    }


    private PaperExecutionQuote createRestQuote(
        Stock stock,
        MarketQuoteResponse marketQuote
    ) {

        log.info(
            "REST quote raw timestamps: symbol={}, token={}, "
                + "rawFeed={}, rawTrade={}, receivedAt={}, "
                + "source=ANGEL_ONE_REST",
            stock.getSymbol(),
            stock.getSymbolToken(),
            marketQuote.exchangeFeedTime(),
            marketQuote.exchangeTradeTime(),
            marketQuote.fetchedAt()
        );

        Instant marketTimestamp =
            PaperQuoteTimestampResolver.resolve(
                marketQuote.exchangeFeedTime(),
                marketQuote.exchangeTradeTime()
            );

        log.info(
            "REST quote parsed timestamp: symbol={}, token={}, "
                + "parsedMarketTimestamp={}, receivedAt={}, "
                + "source=ANGEL_ONE_REST",
            stock.getSymbol(),
            stock.getSymbolToken(),
            marketTimestamp,
            marketQuote.fetchedAt()
        );

        return new PaperExecutionQuote(
            stock.getId(),
            marketQuote.exchange(),
            marketQuote.symbolToken(),
            marketQuote.ltp(),
            PaperQuoteSource.ANGEL_ONE_REST,
            marketTimestamp,
            marketQuote.fetchedAt(),
            marketQuote.stale()
        );

    }


    private String instrumentKey(
        String exchange,
        String token
    ) {

        return exchange + ":" + token;

    }

}
