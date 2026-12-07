package com.tradex.exchange.papertrading.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.dto.MarketQuoteResponse;
import com.tradex.exchange.marketdata.service.BatchMarketQuoteService;
import com.tradex.exchange.papertrading.dto.PaperHoldingResponse;
import com.tradex.exchange.papertrading.service
    .PaperHoldingSnapshotService.HoldingSnapshot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaperPortfolioValuationService {

    private static final int QUOTE_BATCH_SIZE = 50;

    private static final Duration MAX_RECENT_QUOTE_AGE =
        Duration.ofSeconds(30);

    private static final BigDecimal ONE_HUNDRED =
        BigDecimal.valueOf(100);

    private final PaperHoldingSnapshotService snapshotService;

    private final BatchMarketQuoteService batchMarketQuoteService;


    // ==========================================
    // GET VALUED HOLDINGS
    // ==========================================

    public List<PaperHoldingResponse> getHoldings(
        Long userId
    ) {

        List<HoldingSnapshot> holdings =
            snapshotService.getHoldings(userId);

        if (holdings.isEmpty()) {
            return List.of();
        }

        List<String> symbols = holdings.stream()
            .map(HoldingSnapshot::symbol)
            .distinct()
            .toList();

        Map<String, MarketQuoteResponse> quoteMap =
            fetchQuotes(symbols);

        Instant now = Instant.now();

        return holdings.stream()

            .map(holding -> {

                String key = createInstrumentKey(
                    holding.exchange(),
                    holding.symbolToken()
                );

                MarketQuoteResponse quote =
                    quoteMap.get(key);

                return calculateHolding(
                    holding,
                    quote,
                    now
                );

            })

            .toList();
    }


    // ==========================================
    // FETCH QUOTES IN BATCHES
    // ==========================================

    private Map<String, MarketQuoteResponse> fetchQuotes(
        List<String> symbols
    ) {

        Map<String, MarketQuoteResponse> quoteMap =
            new HashMap<>();

        for (
            int start = 0;
            start < symbols.size();
            start += QUOTE_BATCH_SIZE
        ) {

            int end = Math.min(
                start + QUOTE_BATCH_SIZE,
                symbols.size()
            );

            List<String> batch = new ArrayList<>(
                symbols.subList(start, end)
            );

            try {

                var response =
                    batchMarketQuoteService.getQuotes(batch);

                for (
                    MarketQuoteResponse quote
                    : response.quotes()
                ) {

                    String key = createInstrumentKey(

                        quote.exchange(),

                        quote.symbolToken()
                    );

                    quoteMap.put(key, quote);
                }

            } catch (ResponseStatusException exception) {

                log.warn(
                    "Portfolio quote batch unavailable: {}",
                    exception.getStatusCode()
                );
            }
        }

        return quoteMap;
    }


    // ==========================================
    // CALCULATE INDIVIDUAL HOLDING
    // ==========================================

    private PaperHoldingResponse calculateHolding(

        HoldingSnapshot holding,

        MarketQuoteResponse quote,

        Instant now

    ) {

        BigDecimal currentPrice = null;

        BigDecimal currentValue = null;

        BigDecimal unrealizedPnl = null;

        BigDecimal returnPercentage = null;

        Instant quoteFetchedAt = null;

        boolean staleQuote = true;

        boolean valuationAvailable = false;


        if (
            quote != null &&
            quote.ltp() != null &&
            quote.ltp().signum() > 0
        ) {

            currentPrice = quote.ltp();

            quoteFetchedAt = quote.fetchedAt();

            staleQuote = quote.stale()

                || quoteFetchedAt == null

                || quoteFetchedAt.isAfter(now)

                || Duration.between(
                    quoteFetchedAt,
                    now
                ).compareTo(MAX_RECENT_QUOTE_AGE) > 0;


            currentValue = currentPrice

                .multiply(
                    BigDecimal.valueOf(
                        holding.totalQuantity()
                    )
                )

                .setScale(
                    2,
                    RoundingMode.HALF_UP
                );


            unrealizedPnl = currentValue.subtract(
                holding.investedValue()
            );


            if (holding.investedValue().signum() > 0) {

                returnPercentage = unrealizedPnl

                    .multiply(ONE_HUNDRED)

                    .divide(
                        holding.investedValue(),
                        2,
                        RoundingMode.HALF_UP
                    );
            }

            valuationAvailable = true;
        }


        return new PaperHoldingResponse(

            holding.holdingId(),

            holding.stockId(),

            holding.symbol(),

            holding.companyName(),

            holding.exchange(),

            holding.symbolToken(),

            holding.availableQuantity(),

            holding.lockedQuantity(),

            holding.totalQuantity(),

            holding.averageBuyPrice(),

            currentPrice,

            holding.investedValue(),

            currentValue,

            unrealizedPnl,

            returnPercentage,

            quoteFetchedAt,

            staleQuote,

            valuationAvailable
        );
    }


    private String createInstrumentKey(
        String exchange,
        String token
    ) {

        return exchange + ":" + token;
    }
}