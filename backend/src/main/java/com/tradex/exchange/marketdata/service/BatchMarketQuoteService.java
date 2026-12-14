package com.tradex.exchange.marketdata.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.config.AngelOneConfig;
import com.tradex.exchange.marketdata.dto.AngelOneSession;
import com.tradex.exchange.marketdata.dto.BatchQuoteResponse;
import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.dto.UnavailableQuote;
import com.tradex.exchange.marketdata.exception.ProviderRateLimitException;
import com.tradex.exchange.marketdata.model.InstrumentMaster;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchMarketQuoteService {

    private static final int MAX_BATCH_SIZE = 50;

    private static final int MAX_SYMBOL_LENGTH = 100;

    private static final String QUOTE_ENDPOINT =
        "/rest/secure/angelbroking/market/v1/quote/";

    private final AngelOneConfig config;

    private final AngelOneAuthService authService;

    private final InstrumentService instrumentService;

    private final MarketQuoteRateLimiter rateLimiter;

    private final MarketQuoteCache marketQuoteCache;

    private final Object quoteFetchLock = new Object();

    private final RestClient restClient = RestClient.create();


    // ==========================================
    // PUBLIC BATCH QUOTE METHOD
    // ==========================================

    public BatchQuoteResponse getQuotes(List<String> symbols) {

        validateSymbols(symbols);

        Map<String, InstrumentMaster> instruments =
            new LinkedHashMap<>();

        List<UnavailableQuote> unavailable =
            new ArrayList<>();

        List<String> normalizedSymbols = symbols.stream()
            .map(symbol -> symbol.trim().toUpperCase(Locale.ROOT))
            .map(symbol ->
                symbol.endsWith("-EQ")
                    ? symbol
                    : symbol + "-EQ"
            )
            .distinct()
            .toList();

        // Resolve instruments and remove duplicates.

        for (String symbol : normalizedSymbols) {

            try {

                InstrumentMaster instrument =
                    instrumentService.resolve(symbol);

                String key = createKey(
                    instrument.exchange(),
                    instrument.token()
                );

                instruments.putIfAbsent(key, instrument);

            } catch (ResponseStatusException exception) {

                if (exception.getStatusCode().value() != 404) {
                    throw exception;
                }

                unavailable.add(
                    new UnavailableQuote(
                        "NSE",
                        symbol,
                        null,
                        "Instrument not found"
                    )
                );
            }
        }

        int requestedCount =
            instruments.size() + unavailable.size();

        // Avoid provider calls when all symbols are invalid.

        if (instruments.isEmpty()) {

            return new BatchQuoteResponse(
                List.of(),
                unavailable,
                requestedCount,
                0,
                unavailable.size(),
                Instant.now()
            );
        }

        return getCachedQuotes(
            instruments,
            unavailable,
            requestedCount
        );
    }


    public BatchQuoteResponse refreshQuotes(
        List<String> symbols
    ) {

        validateSymbols(symbols);

        log.info(
            "Refreshing market quote cache: requested={}",
            symbols.size()
        );

        for (String symbol : symbols) {

            String normalized =
                symbol.trim()
                    .toUpperCase(Locale.ROOT);

            if (!normalized.endsWith("-EQ")) {
                normalized += "-EQ";
            }

            try {

                InstrumentMaster instrument =
                    instrumentService.resolve(normalized);

                marketQuoteCache.invalidate(
                    instrument.exchange(),
                    instrument.token()
                );

            } catch (ResponseStatusException exception) {

                if (
                    exception.getStatusCode().value() != 404
                ) {
                    throw exception;
                }

            }

        }

        return getQuotes(symbols);

    }


    // ==========================================
    // SHARED QUOTE CACHE
    // ==========================================

    private BatchQuoteResponse getCachedQuotes(
        Map<String, InstrumentMaster> instruments,
        List<UnavailableQuote> unavailable,
        int requestedCount
    ) {

        synchronized (quoteFetchLock) {

            Map<String, MarketQuoteResponse> resolvedQuotes =
                new LinkedHashMap<>();

            Map<String, InstrumentMaster> missingInstruments =
                new LinkedHashMap<>();

            // Check the shared fresh cache.

            for (var entry : instruments.entrySet()) {

                InstrumentMaster instrument = entry.getValue();

                MarketQuoteResponse cachedQuote =
                    marketQuoteCache.getFresh(
                        instrument.exchange(),
                        instrument.token()
                    );

                if (cachedQuote != null) {

                    resolvedQuotes.put(
                        entry.getKey(),
                        cachedQuote
                    );

                    log.debug(
                        "Market quote cache hit: symbol={}, token={}",
                        instrument.symbol(),
                        instrument.token()
                    );

                } else {

                    missingInstruments.put(
                        entry.getKey(),
                        instrument
                    );

                    log.debug(
                        "Market quote cache miss: symbol={}, token={}",
                        instrument.symbol(),
                        instrument.token()
                    );
                }
            }

            log.debug(
                "Market quote cache: requested={}, hits={}, misses={}",
                instruments.size(),
                resolvedQuotes.size(),
                missingInstruments.size()
            );

            // Fetch only missing or expired instruments.

            if (!missingInstruments.isEmpty()) {

                loadMissingQuotes(
                    missingInstruments,
                    resolvedQuotes,
                    unavailable
                );
            }

            // Preserve the requested instrument order.

            List<MarketQuoteResponse> quotes =
                new ArrayList<>();

            for (String key : instruments.keySet()) {

                MarketQuoteResponse quote =
                    resolvedQuotes.get(key);

                if (quote != null) {
                    quotes.add(quote);
                }
            }

            return new BatchQuoteResponse(
                quotes,
                unavailable,
                requestedCount,
                quotes.size(),
                unavailable.size(),
                Instant.now()
            );
        }
    }


    // ==========================================
    // LOAD MISSING QUOTES
    // ==========================================

    private void loadMissingQuotes(
        Map<String, InstrumentMaster> missingInstruments,
        Map<String, MarketQuoteResponse> resolvedQuotes,
        List<UnavailableQuote> unavailable
    ) {

        try {

            BatchQuoteResponse providerResponse =
                fetchQuotes(
                    missingInstruments,
                    new ArrayList<>(),
                    missingInstruments.size()
                );

            // Store successfully fetched quotes.

            for (MarketQuoteResponse quote :
                providerResponse.quotes()) {

                marketQuoteCache.put(quote);

                String key = createKey(
                    quote.exchange(),
                    quote.symbolToken()
                );

                resolvedQuotes.put(key, quote);
            }

            // Handle instruments missing from provider response.

            for (var entry : missingInstruments.entrySet()) {

                if (!resolvedQuotes.containsKey(entry.getKey())) {

                    resolveStaleQuote(
                        entry.getKey(),
                        entry.getValue(),
                        resolvedQuotes,
                        unavailable
                    );
                }
            }

        } catch (ResponseStatusException exception) {

            int status = exception.getStatusCode().value();

            boolean recoverable =
                status == 429 ||
                status == 502 ||
                status == 503 ||
                status == 504;

            if (!recoverable) {
                throw exception;
            }

            log.warn(
                "Market quote provider unavailable: status={}, missing={}",
                status,
                missingInstruments.size()
            );

            // Fall back to previously cached quotes.

            for (var entry : missingInstruments.entrySet()) {

                if (!resolvedQuotes.containsKey(entry.getKey())) {

                    resolveStaleQuote(
                        entry.getKey(),
                        entry.getValue(),
                        resolvedQuotes,
                        unavailable
                    );
                }
            }

            // Preserve the original provider error if no
            // usable fresh or stale quotes are available.

            if (resolvedQuotes.isEmpty()) {
                throw exception;
            }
        }
    }


    // ==========================================
    // STALE QUOTE FALLBACK
    // ==========================================

    private void resolveStaleQuote(
        String key,
        InstrumentMaster instrument,
        Map<String, MarketQuoteResponse> resolvedQuotes,
        List<UnavailableQuote> unavailable
    ) {

        MarketQuoteResponse staleQuote =
            marketQuoteCache.getStale(
                instrument.exchange(),
                instrument.token()
            );

        if (staleQuote != null) {

            resolvedQuotes.put(key, staleQuote);

            log.debug(
                "Serving stale market quote: symbol={}",
                instrument.symbol()
            );

            return;
        }

        unavailable.add(
            new UnavailableQuote(
                instrument.exchange(),
                instrument.symbol(),
                instrument.token(),
                "Market quote currently unavailable"
            )
        );
    }


    // ==========================================
    // FETCH PROVIDER BATCH
    // ==========================================

    private BatchQuoteResponse fetchQuotes(
        Map<String, InstrumentMaster> instruments,
        List<UnavailableQuote> unavailable,
        int requestedCount
    ) {

        Map<String, List<String>> exchangeTokens =
            new LinkedHashMap<>();

        for (InstrumentMaster instrument : instruments.values()) {

            exchangeTokens
                .computeIfAbsent(
                    instrument.exchange(),
                    exchange -> new ArrayList<>()
                )
                .add(instrument.token());
        }

        Map<String, Object> requestBody = Map.of(
            "mode", "FULL",
            "exchangeTokens", exchangeTokens
        );

        AngelOneSession session = authService.getSession();

        rateLimiter.acquire();

        log.debug(
            "Fetching market batch quotes for {} instruments",
            instruments.size()
        );

        Map<?, ?> response;

        try {

            response = restClient.post()

                .uri(config.getBaseUrl() + QUOTE_ENDPOINT)

                .header(
                    "Authorization",
                    "Bearer " + session.jwtToken()
                )

                .header("Content-Type", "application/json")

                .header("Accept", "application/json")

                .header("X-UserType", "USER")

                .header("X-SourceID", "WEB")

                .header(
                    "X-PrivateKey",
                    config.getApiKey()
                )

                .header(
                    "X-ClientLocalIP",
                    config.getLocalIp()
                )

                .header(
                    "X-ClientPublicIP",
                    config.getPublicIp()
                )

                .header(
                    "X-MACAddress",
                    config.getMacAddress()
                )

                .body(requestBody)

                .retrieve()

                .body(Map.class);

        } catch (RestClientResponseException exception) {

            int status = exception.getStatusCode().value();

            if (status == 429) {

                rateLimiter.activateCooldown();

                throw new ProviderRateLimitException(
                    "Angel One market quote rate limit exceeded"
                );
            }

            if (status == 403) {
                rateLimiter.activateCooldown();
            }

            log.warn(
                "Market quote provider returned HTTP {}",
                status
            );

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Market quote provider request failed",
                exception
            );

        } catch (RestClientException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to connect to market quote provider",
                exception
            );
        }

        validateProviderResponse(response);

        Map<?, ?> data = (Map<?, ?>) response.get("data");

        if (!(data.get("fetched") instanceof List<?> fetched)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Invalid fetched quotes response"
            );
        }

        Instant fetchedAt = Instant.now();

        Map<String, MarketQuoteResponse> quotes =
            new LinkedHashMap<>();

        // Parse successful provider quotes.

        for (Object item : fetched) {

            if (!(item instanceof Map<?, ?> quote)) {
                continue;
            }

            String exchange =
                toStringValue(quote.get("exchange"));

            String token =
                toStringValue(quote.get("symbolToken"));

            String key = createKey(exchange, token);

            InstrumentMaster instrument =
                instruments.get(key);

            if (instrument == null) {
                continue;
            }

            try {

                MarketQuoteResponse parsedQuote =
                    parseQuote(
                        quote,
                        instrument,
                        fetchedAt
                    );

                quotes.put(key, parsedQuote);

            } catch (ArithmeticException |
                     IllegalArgumentException exception) {

                log.warn(
                    "Unable to parse market quote for {}",
                    instrument.symbol()
                );
            }
        }

        // Identify instruments missing from provider response.

        for (var entry : instruments.entrySet()) {

            if (quotes.containsKey(entry.getKey())) {
                continue;
            }

            InstrumentMaster instrument = entry.getValue();

            unavailable.add(
                new UnavailableQuote(
                    instrument.exchange(),
                    instrument.symbol(),
                    instrument.token(),
                    "Valid market quote not returned by provider"
                )
            );
        }

        log.debug(
            "Batch quotes completed: requested={}, fetched={}, unavailable={}",
            requestedCount,
            quotes.size(),
            unavailable.size()
        );

        return new BatchQuoteResponse(
            new ArrayList<>(quotes.values()),
            unavailable,
            requestedCount,
            quotes.size(),
            unavailable.size(),
            fetchedAt
        );
    }


    // ==========================================
    // PARSE MARKET QUOTE
    // ==========================================

    private MarketQuoteResponse parseQuote(
        Map<?, ?> quote,
        InstrumentMaster instrument,
        Instant fetchedAt
    ) {

        BigDecimal ltp = toDecimal(quote.get("ltp"));

        if (ltp == null || ltp.signum() <= 0) {

            throw new IllegalArgumentException(
                "Invalid last traded price"
            );
        }

        return new MarketQuoteResponse(
            instrument.exchange(),
            instrument.symbol(),
            instrument.token(),
            toDecimal(quote.get("open")),
            toDecimal(quote.get("high")),
            toDecimal(quote.get("low")),
            toDecimal(quote.get("close")),
            ltp,
            toDecimal(quote.get("netChange")),
            toDecimal(quote.get("percentChange")),
            toDecimal(quote.get("avgPrice")),
            toLong(quote.get("tradeVolume")),
            toStringValue(quote.get("exchFeedTime")),
            toStringValue(quote.get("exchTradeTime")),
            fetchedAt
        );
    }


    // ==========================================
    // VALIDATE REQUEST
    // ==========================================

    private void validateSymbols(List<String> symbols) {

        if (symbols == null || symbols.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "At least one symbol is required"
            );
        }

        if (symbols.size() > MAX_BATCH_SIZE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Maximum 50 symbols are allowed"
            );
        }

        for (String symbol : symbols) {

            if (
                symbol == null ||
                symbol.isBlank() ||
                symbol.trim().length() > MAX_SYMBOL_LENGTH
            ) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid market symbol"
                );
            }
        }
    }


    // ==========================================
    // VALIDATE PROVIDER RESPONSE
    // ==========================================

    private void validateProviderResponse(Map<?, ?> response) {

        if (response == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Empty market quote response"
            );
        }

        if (!Boolean.TRUE.equals(response.get("status"))) {

            String errorCode =
                String.valueOf(response.get("errorcode"));

            String message =
                String.valueOf(response.get("message"))
                    .toLowerCase(Locale.ROOT);

            if (
                "AB1021".equals(errorCode) ||
                message.contains("too many requests") ||
                message.contains("rate limit")
            ) {

                rateLimiter.activateCooldown();

                throw new ProviderRateLimitException(
                    "Angel One market quote rate limit exceeded"
                );
            }

            log.warn(
                "Market quote provider rejected request: code={}",
                errorCode
            );

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Market quote provider rejected the request"
            );
        }

        if (!(response.get("data") instanceof Map<?, ?>)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Invalid market quote response"
            );
        }
    }


    // ==========================================
    // UTILITY METHODS
    // ==========================================

    private String createKey(
        String exchange,
        String token
    ) {

        return exchange + ":" + token;
    }


    private BigDecimal toDecimal(Object value) {

        if (value == null) {
            return null;
        }

        return new BigDecimal(value.toString());
    }


    private Long toLong(Object value) {

        if (value == null) {
            return null;
        }

        return new BigDecimal(
            value.toString()
        ).longValueExact();
    }


    private String toStringValue(Object value) {

        return value == null
            ? null
            : value.toString();
    }
}