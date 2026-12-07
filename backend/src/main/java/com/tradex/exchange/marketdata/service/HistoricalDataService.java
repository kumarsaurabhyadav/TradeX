package com.tradex.exchange.marketdata.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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
import com.tradex.exchange.marketdata.dto.HistoricalCandle;
import com.tradex.exchange.marketdata.dto.HistoricalDataResponse;
import com.tradex.exchange.marketdata.exception.ProviderRateLimitException;
import com.tradex.exchange.marketdata.model.CandleInterval;
import com.tradex.exchange.marketdata.model.HistoricalCacheKey;
import com.tradex.exchange.marketdata.model.InstrumentMaster;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalDataService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AngelOneConfig config;

    private final AngelOneAuthService authService;

    private final InstrumentService instrumentService;

    private final HistoricalDataCache historicalDataCache;

    private final HistoricalRateLimiter historicalRateLimiter;

    private final RestClient restClient =
        RestClient.create();


    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId MARKET_ZONE =
        ZoneId.of("Asia/Kolkata");

    private static final DateTimeFormatter REQUEST_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final int MAX_ATTEMPTS = 2;

    private static final long INITIAL_RETRY_DELAY_MS = 2000;


    // ==========================================
    // GET HISTORICAL DATA
    // ==========================================

    public HistoricalDataResponse getHistoricalData(
        String symbol,
        CandleInterval interval,
        LocalDateTime from,
        LocalDateTime to
    ) {

        validateDateRange(interval, from, to);

        InstrumentMaster instrument =
            instrumentService.resolve(symbol);

        HistoricalCacheKey cacheKey =
            new HistoricalCacheKey(
                instrument.exchange(),
                instrument.token(),
                interval,
                from,
                to
            );

        return historicalDataCache.getOrLoad(
            cacheKey,
            () -> fetchWithRetry(
                instrument,
                interval,
                from,
                to
            )
        );
    }


    // ==========================================
    // CONTROLLED PROVIDER RETRY
    // ==========================================

    private HistoricalDataResponse fetchWithRetry(
        InstrumentMaster instrument,
        CandleInterval interval,
        LocalDateTime from,
        LocalDateTime to
    ) {

        long retryDelay = INITIAL_RETRY_DELAY_MS;

        for (
            int attempt = 1;
            attempt <= MAX_ATTEMPTS;
            attempt++
        ) {

            try {

                return fetchHistoricalData(
                    instrument,
                    interval,
                    from,
                    to
                );

            } catch (ProviderRateLimitException exception) {

                // Never immediately retry rate-limited requests.

                throw exception;

            } catch (ResponseStatusException exception) {

                boolean retryAllowed =
                    attempt < MAX_ATTEMPTS
                    && isRetryable(exception);

                if (!retryAllowed) {
                    throw exception;
                }

                log.warn(
                    "Retrying historical provider request: "
                    + "symbol={}, interval={}, attempt={}, "
                    + "delayMs={}",

                    instrument.symbol(),
                    interval,
                    attempt + 1,
                    retryDelay
                );

                waitBeforeRetry(retryDelay);

                retryDelay *= 2;
            }
        }

        throw new ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Historical provider retry attempts exhausted"
        );
    }


    // ==========================================
    // RETRY ERROR CLASSIFICATION
    // ==========================================

    private boolean isRetryable(
        ResponseStatusException exception
    ) {

        Throwable cause = exception.getCause();

        if (
            cause instanceof
                RestClientResponseException providerException
        ) {

            int status =
                providerException.getStatusCode().value();

            return status == 500
                || status == 502
                || status == 503
                || status == 504;
        }

        return cause instanceof RestClientException;
    }


    // ==========================================
    // RETRY DELAY
    // ==========================================

    private void waitBeforeRetry(long delay) {

        try {

            Thread.sleep(delay);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Historical data request interrupted",
                exception
            );
        }
    }


    // ==========================================
    // FETCH HISTORICAL DATA FROM ANGEL ONE
    // ==========================================

    private HistoricalDataResponse fetchHistoricalData(
        InstrumentMaster instrument,
        CandleInterval interval,
        LocalDateTime from,
        LocalDateTime to
    ) {

        AngelOneSession session =
            authService.getSession();

        // Every outgoing historical request,
        // including retries, requires permission.

        historicalRateLimiter.acquire();

        log.debug(
            "Sending historical provider request: "
            + "symbol={}, exchange={}, interval={}, "
            + "from={}, to={}",

            instrument.symbol(),
            instrument.exchange(),
            interval,
            from,
            to
        );

        Map<String, String> requestBody = Map.of(
            "exchange", instrument.exchange(),
            "symboltoken", instrument.token(),
            "interval", interval.name(),
            "fromdate", from.format(REQUEST_FORMAT),
            "todate", to.format(REQUEST_FORMAT)
        );

        Map<?, ?> response;


        // ======================================
        // PROVIDER API REQUEST
        // ======================================

        try {

            response = restClient.post()

                .uri(
                    config.getBaseUrl()
                    + "/rest/secure/angelbroking/historical/v1/getCandleData"
                )

                .header(
                    "Authorization",
                    "Bearer " + session.jwtToken()
                )

                .header(
                    "Content-Type",
                    "application/json"
                )

                .header(
                    "Accept",
                    "application/json"
                )

                .header(
                    "X-UserType",
                    "USER"
                )

                .header(
                    "X-SourceID",
                    "WEB"
                )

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


        // ======================================
        // PROVIDER HTTP ERROR HANDLING
        // ======================================

        } catch (RestClientResponseException exception) {

            int status =
                exception.getStatusCode().value();

            var headers =
                exception.getResponseHeaders();

            String contentType =
                headers == null
                    || headers.getContentType() == null

                    ? "UNKNOWN"

                    : headers.getContentType().toString();

            boolean retryAfterPresent =
            headers != null
            && headers.getFirst("Retry-After") != null;

            log.warn(
                "Historical provider HTTP request failed: "
                + "symbol={}, exchange={}, interval={}, "
                + "from={}, to={}, httpStatus={}, "
                + "contentType={}, retryAfterPresent={}",

                instrument.symbol(),
                instrument.exchange(),
                interval,
                from,
                to,
                status,
                contentType,
                retryAfterPresent
            );


            // HTTP 429: Provider rate limit exceeded.

            if (status == 429) {

                historicalRateLimiter.activateCooldown();

                throw new ProviderRateLimitException(
                    "Historical market data provider rate limit exceeded",
                    exception
                );
            }


            // HTTP 403: Provider access denied.

            if (status == 403) {

                log.warn(
                    "Historical provider access denied. "
                    + "Automatic authentication retry suppressed."
                );
            }


            // HTTP 401: Provider authentication rejected.

            if (status == 401) {

                log.warn(
                    "Historical provider authentication rejected. "
                    + "Session validation required."
                );
            }

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to fetch historical market data",
                exception
            );


        // ======================================
        // PROVIDER COMMUNICATION ERROR
        // ======================================

        } catch (RestClientException exception) {

            log.warn(
                "Historical provider communication failed: "
                + "symbol={}, interval={}, exceptionType={}",

                instrument.symbol(),
                interval,
                exception.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to fetch historical market data",
                exception
            );
        }


        // ======================================
        // VALIDATE PROVIDER RESPONSE
        // ======================================

        if (
            response == null
            || !Boolean.TRUE.equals(response.get("status"))
        ) {

            String errorCode = response == null

                ? "NO_RESPONSE"

                : String.valueOf(
                    response.get("errorcode")
                );

            String providerMessage = response == null

                ? "Empty provider response"

                : String.valueOf(
                    response.get("message")
                );

            log.warn(
                "Historical market data request failed: "
                + "symbol={}, exchange={}, interval={}, "
                + "from={}, to={}, errorCode={}, "
                + "providerMessage={}",

                instrument.symbol(),
                instrument.exchange(),
                interval,
                from,
                to,
                errorCode,
                providerMessage
            );


            // Handle Angel One application-level
            // rate-limit response.

            if (
                "AB1021".equalsIgnoreCase(errorCode)

                || providerMessage
                    .toLowerCase(Locale.ROOT)
                    .contains("too many requests")
            ) {

                historicalRateLimiter.activateCooldown();

                throw new ProviderRateLimitException(
                    "Historical market data provider rate limit exceeded"
                );
            }

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Historical data request failed: " + errorCode
            );
        }


        // ======================================
        // EXTRACT HISTORICAL CANDLES
        // ======================================

        Object data = response.get("data");

        if (!(data instanceof List<?> rows)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Invalid historical data response"
            );
        }

        List<HistoricalCandle> candles =
            new ArrayList<>();

        for (Object row : rows) {

            if (
                !(row instanceof List<?> values)
                || values.size() != 6
            ) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid historical candle format"
                );
            }

            candles.add(parseCandle(values));
        }

        candles.sort(
            Comparator.comparing(
                HistoricalCandle::timestamp
            )
        );

        log.info(
            "Historical market data fetched successfully: "
            + "symbol={}, interval={}, candles={}",

            instrument.symbol(),
            interval,
            candles.size()
        );


        // ======================================
        // BUILD RESPONSE
        // ======================================

        return new HistoricalDataResponse(
            instrument.exchange(),
            instrument.symbol(),
            instrument.token(),
            interval,
            from,
            to,
            candles.size(),
            candles
        );
    }


    // ==========================================
    // PARSE HISTORICAL CANDLE
    // ==========================================

    private HistoricalCandle parseCandle(
        List<?> values
    ) {

        try {

            return new HistoricalCandle(

                OffsetDateTime.parse(
                    values.get(0).toString()
                ),

                toDecimal(values.get(1)),

                toDecimal(values.get(2)),

                toDecimal(values.get(3)),

                toDecimal(values.get(4)),

                toDecimal(values.get(5))
                    .longValueExact()
            );

        } catch (RuntimeException exception) {

            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Unable to parse historical candle",
                exception
            );
        }
    }


    // ==========================================
    // DECIMAL CONVERSION
    // ==========================================

    private BigDecimal toDecimal(Object value) {

        return new BigDecimal(
            value.toString()
        );
    }


    // ==========================================
    // VALIDATE HISTORICAL DATE RANGE
    // ==========================================

    private void validateDateRange(
        CandleInterval interval,
        LocalDateTime from,
        LocalDateTime to
    ) {

        if (
            interval == null
            || from == null
            || to == null
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Interval, from and to are required"
            );
        }

        if (!from.isBefore(to)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "From date must be before to date"
            );
        }

        if (
            to.isAfter(
                LocalDateTime.now(MARKET_ZONE)
            )
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "To date cannot be in the future"
            );
        }

        Duration requestedDuration =
            Duration.between(from, to);

        Duration maximumDuration =
            Duration.ofDays(
                interval.getMaxDays()
            );

        if (
            requestedDuration.compareTo(
                maximumDuration
            ) > 0
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Maximum allowed date range is "
                    + interval.getMaxDays()
                    + " days for "
                    + interval.name()
            );
        }

        if (
            from.getSecond() != 0
            || to.getSecond() != 0
            || from.getNano() != 0
            || to.getNano() != 0
        ) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Date range must use minute precision"
            );
        }
    }
}