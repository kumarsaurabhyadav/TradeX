package com.tradex.exchange.marketdata.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.config.AngelOneConfig;
import com.tradex.exchange.marketdata.dto.InstrumentSearchResponse;
import com.tradex.exchange.marketdata.model.InstrumentMaster;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstrumentService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final int MAX_SEARCH_LENGTH = 100;

    private static final Pattern TEST_INSTRUMENT_PATTERN =
        Pattern.compile("\\d*NSETEST-EQ");

    private final AngelOneConfig config;

    private final RestClient restClient =
        RestClient.create();

    private volatile InstrumentSnapshot snapshot =
        new InstrumentSnapshot(Map.of(), null);

    private record InstrumentSnapshot(
        Map<String, InstrumentMaster> instruments,
        Instant refreshedAt
    ) {}


    // ==========================================
    // REFRESH INSTRUMENT MASTER
    // ==========================================

    public synchronized int refreshInstruments() {

        log.info("Downloading Angel One instrument master");

        long startTime = System.nanoTime();

        List<Map<String, Object>> response =
            restClient.get()

                .uri(config.getInstrumentMasterUrl())

                .retrieve()

                .body(
                    new ParameterizedTypeReference<
                        List<Map<String, Object>>
                    >() {}
                );

        if (response == null || response.isEmpty()) {

            throw new IllegalStateException(
                "Instrument master response is empty"
            );
        }

        Map<String, InstrumentMaster> updatedInstruments =
            new HashMap<>();

        int excludedTestInstruments = 0;


        // ==========================================
        // FILTER NSE EQUITY INSTRUMENTS
        // ==========================================

        for (Map<String, Object> item : response) {

            String exchange = getValue(item, "exch_seg");

            String symbol = getValue(item, "symbol");

            String token = getValue(item, "token");

            String name = getValue(item, "name");


            // Only NSE instruments.

            if (!"NSE".equals(exchange)) {
                continue;
            }


            // Only equity instruments.

            if (!symbol.endsWith("-EQ")) {
                continue;
            }


            // Ignore invalid instrument tokens.

            if (token.isBlank()) {
                continue;
            }


            // Exclude exchange test instruments.

            if (isTestInstrument(symbol)) {

                excludedTestInstruments++;

                continue;
            }


            InstrumentMaster instrument =
                new InstrumentMaster(
                    token,
                    symbol,
                    name,
                    exchange
                );

            updatedInstruments.put(symbol, instrument);
        }


        // ==========================================
        // VALIDATE FILTERED INSTRUMENTS
        // ==========================================

        if (updatedInstruments.isEmpty()) {

            throw new IllegalStateException(
                "No NSE equity instruments found"
            );
        }


        // ==========================================
        // UPDATE IMMUTABLE SNAPSHOT
        // ==========================================

        snapshot = new InstrumentSnapshot(
            Map.copyOf(updatedInstruments),
            Instant.now()
        );

        long durationMs =
            (System.nanoTime() - startTime) / 1_000_000;


        // ==========================================
        // REFRESH STATISTICS
        // ==========================================

        log.info(
            "Loaded {} NSE equity instruments in {} ms",
            snapshot.instruments().size(),
            durationMs
        );

        log.info(
            "Excluded {} NSE test instruments",
            excludedTestInstruments
        );

        return snapshot.instruments().size();
    }


    // ==========================================
    // INITIAL INSTRUMENT LOADING
    // ==========================================

    public void ensureLoaded() {

        if (!snapshot.instruments().isEmpty()) {
            return;
        }

        synchronized (this) {

            if (!snapshot.instruments().isEmpty()) {
                return;
            }

            try {

                refreshInstruments();

            } catch (RuntimeException exception) {

                log.warn(
                    "Initial instrument loading failed: type={}",
                    exception.getClass().getSimpleName()
                );

                throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Instrument master is temporarily unavailable",
                    exception
                );
            }
        }
    }


    // ==========================================
    // RESOLVE STOCK SYMBOL
    // ==========================================

    public InstrumentMaster resolve(String symbol) {

        if (symbol == null || symbol.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Stock symbol is required"
            );
        }

        ensureLoaded();

        String normalized = symbol.trim()
            .toUpperCase(Locale.ROOT);

        if (!normalized.endsWith("-EQ")) {

            normalized += "-EQ";
        }

        InstrumentMaster instrument =
            snapshot.instruments().get(normalized);

        if (instrument == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Instrument not found: " + symbol
            );
        }

        return instrument;
    }


    // ==========================================
    // SEARCH AND PAGINATION
    // ==========================================

    public InstrumentSearchResponse searchInstruments(
        String search,
        int page,
        int size
    ) {

        validatePagination(page, size);

        String searchText = search == null
            ? ""
            : search.trim();

        if (searchText.length() > MAX_SEARCH_LENGTH) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Search query cannot exceed 100 characters"
            );
        }

        ensureLoaded();

        String normalizedSearch =
            searchText.toUpperCase(Locale.ROOT);


        // Capture one immutable snapshot so that a
        // concurrent refresh cannot affect this request.

        InstrumentSnapshot currentSnapshot = snapshot;

        List<InstrumentMaster> matchingInstruments =
            currentSnapshot.instruments()
                .values()
                .stream()

                .filter(instrument ->
                    matchesSearch(
                        instrument,
                        normalizedSearch
                    )
                )

                .sorted(
                    Comparator.comparing(
                        InstrumentMaster::symbol
                    )
                )

                .toList();

        long totalElements =
            matchingInstruments.size();

        int totalPages = (int) Math.ceil(
            (double) totalElements / size
        );

        long offset = (long) page * size;

        int fromIndex = (int) Math.min(
            offset,
            totalElements
        );

        int toIndex = (int) Math.min(
            (long) fromIndex + size,
            totalElements
        );

        List<InstrumentMaster> pageContent =
            matchingInstruments.subList(
                fromIndex,
                toIndex
            );

        boolean first = page == 0;

        boolean hasNext =
            (long) page + 1 < totalPages;

        boolean hasPrevious =
            page > 0 && totalPages > 0;

        boolean last = !hasNext;

        return new InstrumentSearchResponse(

            pageContent,

            searchText,

            page,

            size,

            totalElements,

            totalPages,

            first,

            last,

            hasNext,

            hasPrevious,

            currentSnapshot.refreshedAt()
        );
    }


    // ==========================================
    // SEARCH MATCHING
    // ==========================================

    private boolean matchesSearch(
        InstrumentMaster instrument,
        String search
    ) {

        if (search.isEmpty()) {
            return true;
        }

        String symbol = instrument.symbol()
            .toUpperCase(Locale.ROOT);

        String name = instrument.name()
            .toUpperCase(Locale.ROOT);

        return symbol.contains(search)
            || name.contains(search);
    }


    // ==========================================
    // PAGINATION VALIDATION
    // ==========================================

    private void validatePagination(
        int page,
        int size
    ) {

        if (page < 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Page size must be between 1 and 100"
            );
        }
    }


    // ==========================================
    // CACHE STATUS
    // ==========================================

    public boolean isLoaded() {

        return !snapshot.instruments().isEmpty();
    }

    public int getInstrumentCount() {

        return snapshot.instruments().size();
    }

    public Instant getLastRefreshedAt() {

        return snapshot.refreshedAt();
    }


    // ==========================================
    // TEST INSTRUMENT FILTERING
    // ==========================================

    private boolean isTestInstrument(String symbol) {

        if (symbol == null || symbol.isBlank()) {
            return false;
        }

        String normalizedSymbol = symbol
            .trim()
            .toUpperCase(Locale.ROOT);

        return TEST_INSTRUMENT_PATTERN
            .matcher(normalizedSymbol)
            .matches();
    }


    // ==========================================
    // VALUE EXTRACTION
    // ==========================================

    private String getValue(
        Map<String, Object> item,
        String key
    ) {

        Object value = item.get(key);

        return value == null
            ? ""
            : value.toString();
    }
}