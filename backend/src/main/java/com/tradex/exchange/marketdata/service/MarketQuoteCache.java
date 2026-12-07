package com.tradex.exchange.marketdata.service;

import java.time.Duration;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;

@Component
public class MarketQuoteCache {

    private static final int MAX_CACHE_SIZE = 5000;

    private static final Duration FRESH_TTL =
        Duration.ofSeconds(10);

    private static final Duration STALE_TTL =
        Duration.ofMinutes(30);


    private final Cache<String, MarketQuoteResponse> freshCache;

    private final Cache<String, MarketQuoteResponse> staleCache;


    public MarketQuoteCache() {

        this(FRESH_TTL, STALE_TTL);
    }


    MarketQuoteCache(
        Duration freshTtl,
        Duration staleTtl
    ) {

        this.freshCache = Caffeine.newBuilder()

            .maximumSize(MAX_CACHE_SIZE)

            .expireAfterWrite(freshTtl)

            .recordStats()

            .build();


        this.staleCache = Caffeine.newBuilder()

            .maximumSize(MAX_CACHE_SIZE)

            .expireAfterWrite(staleTtl)

            .recordStats()

            .build();
    }


    public MarketQuoteResponse getFresh(
        String exchange,
        String symbolToken
    ) {

        return freshCache.getIfPresent(

            createKey(exchange, symbolToken)
        );
    }


    public MarketQuoteResponse getStale(
        String exchange,
        String symbolToken
    ) {

        MarketQuoteResponse quote =
            staleCache.getIfPresent(

                createKey(exchange, symbolToken)
            );

        return quote == null
            ? null
            : quote.asStale();
    }


    public void put(MarketQuoteResponse quote) {

        Objects.requireNonNull(quote, "Quote is required");

        if (quote.stale()) {
            return;
        }

        if (
            quote.ltp() == null ||
            quote.ltp().signum() <= 0
        ) {
            return;
        }

        String key = createKey(

            quote.exchange(),

            quote.symbolToken()
        );

        freshCache.put(key, quote);

        staleCache.put(key, quote);
    }


    public void invalidate(
        String exchange,
        String symbolToken
    ) {

        String key = createKey(exchange, symbolToken);

        freshCache.invalidate(key);

        staleCache.invalidate(key);
    }


    public void invalidateAll() {

        freshCache.invalidateAll();

        staleCache.invalidateAll();
    }


    public CacheStats getFreshCacheStats() {

        return freshCache.stats();
    }


    public CacheStats getStaleCacheStats() {

        return staleCache.stats();
    }


    public long getFreshCacheSize() {

        freshCache.cleanUp();

        return freshCache.estimatedSize();
    }


    public long getStaleCacheSize() {

        staleCache.cleanUp();

        return staleCache.estimatedSize();
    }


    private String createKey(
        String exchange,
        String symbolToken
    ) {

        return exchange + ":" + symbolToken;
    }
}