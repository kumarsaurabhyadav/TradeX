package com.tradex.exchange.stock.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.InstrumentSource;

import static org.junit.jupiter.api.Assertions.*;

class MarketInstrumentRegistrationConcurrencyTest
        extends MarketInstrumentTestSupport {


    // ==========================================
    // TEST 1: CONCURRENT SAME SYMBOL
    // ==========================================

    @Test
    void shouldPreventConcurrentDuplicateRegistration()
        throws Exception {

        List<Callable<Stock>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 8; i++) {

            tasks.add(
                () -> registrationService
                    .registerOrGet(symbol)
            );
        }

        List<Stock> results =
            executeConcurrently(tasks);

        assertEquals(8, results.size());

        Set<Long> stockIds = results.stream()
            .map(Stock::getId)
            .collect(Collectors.toSet());

        assertEquals(1, stockIds.size());

        assertTrue(
            results.stream()
                .allMatch(stock ->
                    stock.getInstrumentSource()
                        == InstrumentSource.ANGEL_ONE
                )
        );

        assertEquals(1L, countStocks(symbol));

        assertEquals(1L, countByToken(symbolToken));
    }


    // ==========================================
    // TEST 2: CONCURRENT SYMBOL NORMALIZATION
    // ==========================================

    @Test
    void shouldPreventDuplicatesAcrossSymbolFormats()
        throws Exception {

        List<Callable<Stock>> tasks = List.of(

            () -> registrationService
                .registerOrGet(symbol),

            () -> registrationService
                .registerOrGet(
                    symbol.toLowerCase(Locale.ROOT)
                ),

            () -> registrationService
                .registerOrGet(symbol + "-EQ"),

            () -> registrationService
                .registerOrGet(
                    symbol.toLowerCase(Locale.ROOT)
                        + "-eq"
                ),

            () -> registrationService
                .registerOrGet(" " + symbol + " ")
        );

        List<Stock> results =
            executeConcurrently(tasks);

        Set<Long> stockIds = results.stream()
            .map(Stock::getId)
            .collect(Collectors.toSet());

        assertEquals(5, results.size());

        assertEquals(1, stockIds.size());

        assertEquals(1L, countStocks(symbol));

        assertEquals(1L, countByToken(symbolToken));
    }


    // ==========================================
    // TEST 3: DIFFERENT INSTRUMENTS
    // ==========================================

    @Test
    void shouldRegisterDifferentInstrumentsConcurrently()
        throws Exception {

        List<Callable<Stock>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 4; i++) {

            tasks.add(
                () -> registrationService
                    .registerOrGet(symbol)
            );

            tasks.add(
                () -> registrationService
                    .registerOrGet(secondSymbol)
            );
        }

        List<Stock> results =
            executeConcurrently(tasks);

        assertEquals(8, results.size());

        Set<Long> stockIds = results.stream()
            .map(Stock::getId)
            .collect(Collectors.toSet());

        assertEquals(2, stockIds.size());

        assertEquals(1L, countStocks(symbol));

        assertEquals(1L, countStocks(secondSymbol));

        assertEquals(1L, countByToken(symbolToken));

        assertEquals(
            1L,
            countByToken(secondSymbolToken)
        );

        Stock first = stockRepository
            .findBySymbol(symbol)
            .orElseThrow();

        Stock second = stockRepository
            .findBySymbol(secondSymbol)
            .orElseThrow();

        assertNotEquals(
            first.getId(),
            second.getId()
        );
    }


    // ==========================================
    // TEST 4: EXISTING REGISTERED INSTRUMENT
    // ==========================================

    @Test
    void shouldReturnExistingIdUnderConcurrentRequests()
        throws Exception {

        Stock registered =
            registrationService.registerOrGet(symbol);

        List<Callable<Stock>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 8; i++) {

            tasks.add(
                () -> registrationService
                    .registerOrGet(symbol)
            );
        }

        List<Stock> results =
            executeConcurrently(tasks);

        assertEquals(8, results.size());

        assertTrue(
            results.stream()
                .allMatch(stock ->
                    registered.getId()
                        .equals(stock.getId())
                )
        );

        assertEquals(1L, countStocks(symbol));

        assertEquals(1L, countByToken(symbolToken));
    }


    // ==========================================
    // CONCURRENT EXECUTION HELPER
    // ==========================================

    private List<Stock> executeConcurrently(
        List<Callable<Stock>> tasks
    ) throws Exception {

        ExecutorService executor =
            Executors.newFixedThreadPool(
                tasks.size()
            );

        CountDownLatch readyLatch =
            new CountDownLatch(tasks.size());

        CountDownLatch startLatch =
            new CountDownLatch(1);

        List<Future<Stock>> futures =
            new ArrayList<>();

        try {

            for (Callable<Stock> task : tasks) {

                Future<Stock> future =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        boolean started =
                            startLatch.await(
                                10,
                                TimeUnit.SECONDS
                            );

                        if (!started) {

                            throw new IllegalStateException(
                                "Concurrent test start timeout"
                            );
                        }

                        return task.call();
                    });

                futures.add(future);
            }

            assertTrue(
                readyLatch.await(
                    10,
                    TimeUnit.SECONDS
                ),
                "Worker threads were not ready"
            );

            startLatch.countDown();

            List<Stock> results =
                new ArrayList<>();

            for (Future<Stock> future : futures) {

                results.add(
                    future.get(
                        20,
                        TimeUnit.SECONDS
                    )
                );
            }

            return results;

        } finally {

            startLatch.countDown();

            executor.shutdown();

            if (!executor.awaitTermination(
                    20,
                    TimeUnit.SECONDS)) {

                executor.shutdownNow();

                assertTrue(
                    executor.awaitTermination(
                        10,
                        TimeUnit.SECONDS
                    ),
                    "Concurrent workers did not terminate"
                );
            }
        }
    }
}