package com.tradex.exchange.marketdata.service;

import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.tradex.exchange.marketdata.dto.HistoricalDataResponse;
import com.tradex.exchange.marketdata.model.HistoricalCacheKey;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class HistoricalDataCache {

    // ==========================================
    // CACHE CONFIGURATION
    // ==========================================

    private static final Duration FRESH_CACHE_TTL =
        Duration.ofSeconds(60);

    private static final Duration STALE_CACHE_TTL =
        Duration.ofMinutes(30);

    private static final long MAXIMUM_ENTRIES = 200;


    // ==========================================
    // FRESH CACHE
    // ==========================================

    private final Cache<
        HistoricalCacheKey,
        HistoricalDataResponse
    > freshCache = Caffeine.newBuilder()

        .maximumSize(MAXIMUM_ENTRIES)

        .expireAfterWrite(FRESH_CACHE_TTL)

        .recordStats()

        .build();


    // ==========================================
    // STALE CACHE
    // ==========================================

    private final Cache<
        HistoricalCacheKey,
        HistoricalDataResponse
    > staleCache = Caffeine.newBuilder()

        .maximumSize(MAXIMUM_ENTRIES)

        .expireAfterWrite(STALE_CACHE_TTL)

        .recordStats()

        .build();


    // ==========================================
    // GET OR LOAD HISTORICAL DATA
    // ==========================================

    public HistoricalDataResponse getOrLoad(

        HistoricalCacheKey key,

        Supplier<HistoricalDataResponse> loader

    ) {

        try {

            return freshCache.get(key, cacheKey -> {

                log.info(

                    "Loading historical data from provider: "
                    + "exchange={}, token={}, interval={}, "
                    + "from={}, to={}",

                    cacheKey.exchange(),

                    cacheKey.symbolToken(),

                    cacheKey.interval(),

                    cacheKey.from(),

                    cacheKey.to()
                );

                HistoricalDataResponse response =
                    loader.get();

                staleCache.put(
                    cacheKey,
                    response
                );

                return response;
            });

        } catch (ResponseStatusException exception) {

            if (!isFallbackAllowed(exception)) {

                throw exception;
            }

            HistoricalDataResponse staleResponse =
                staleCache.getIfPresent(key);

            if (staleResponse != null) {

                log.warn(

                    "Serving stale historical data: "
                    + "exchange={}, token={}, interval={}, "
                    + "fetchedAt={}",

                    key.exchange(),

                    key.symbolToken(),

                    key.interval(),

                    staleResponse.fetchedAt()
                );

                return staleResponse.asStale();
            }

            throw exception;
        }
    }


    // ==========================================
    // FALLBACK ERROR CLASSIFICATION
    // ==========================================

    private boolean isFallbackAllowed(
        ResponseStatusException exception
    ) {

        int status =
            exception.getStatusCode().value();

        return status == 429

            || status == 502

            || status == 503

            || status == 504;
    }


    // ==========================================
    // INVALIDATE CACHE ENTRY
    // ==========================================

    public void invalidate(HistoricalCacheKey key) {

        freshCache.invalidate(key);

        staleCache.invalidate(key);
    }


    // ==========================================
    // INVALIDATE ALL CACHE ENTRIES
    // ==========================================

    public void invalidateAll() {

        freshCache.invalidateAll();

        staleCache.invalidateAll();

        log.info(
            "Historical data caches cleared"
        );
    }


    // ==========================================
    // CACHE SIZE
    // ==========================================

    public long estimatedSize() {

        return freshCache.estimatedSize();
    }


    public long estimatedStaleSize() {

        return staleCache.estimatedSize();
    }


    // ==========================================
    // CACHE STATISTICS
    // ==========================================

    public CacheStats getStats() {

        return freshCache.stats();
    }


    public CacheStats getStaleStats() {

        return staleCache.stats();
    }
}