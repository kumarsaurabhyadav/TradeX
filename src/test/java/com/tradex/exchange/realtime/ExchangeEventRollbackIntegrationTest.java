package com.tradex.exchange.realtime;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.tradex.exchange.realtime.event.ExchangeUpdateEvent;
import com.tradex.exchange.realtime.service.RealtimePublisher;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.model.StockStatus;
import com.tradex.exchange.stock.repository.StockRepository;

@SpringBootTest
@ActiveProfiles("test")
class ExchangeEventRollbackIntegrationTest {

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private StockRepository stockRepository;

    @MockitoBean
    private RealtimePublisher realtimePublisher;

    private TransactionTemplate transactionTemplate;

    private Long stockId;

    private String symbol;


    // ==============================
    // TEST SETUP
    // ==============================

    @BeforeEach
    void setUp() {

        transactionTemplate =
            new TransactionTemplate(transactionManager);

        symbol = "RTTEST" + UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 10)
            .toUpperCase();

        Stock stock = new Stock();

        stock.setSymbol(symbol);

        stock.setCompanyName("Realtime Integration Test Stock");

        stock.setCurrentPrice(
            new BigDecimal("100.00")
        );

        stock.setPreviousClose(
            new BigDecimal("95.00")
        );

        stock.setTotalVolume(0L);

        stock.setStatus(StockStatus.ACTIVE);

        Stock savedStock =
            stockRepository.saveAndFlush(stock);

        stockId = savedStock.getId();

        assertNotNull(stockId);

        assertTrue(
            stockRepository.existsBySymbol(symbol)
        );
    }


    // ==============================
    // TEST CLEANUP
    // ==============================

    @AfterEach
    void cleanUp() {

        if (stockId != null) {

            stockRepository.deleteById(stockId);

            stockRepository.flush();
        }
    }


    // ==============================
    // CREATE TEST EVENT
    // ==============================

    private ExchangeUpdateEvent createEvent() {

        return new ExchangeUpdateEvent(

            stockId,

            Set.of(),

            Set.of(),

            false
        );
    }


    // ==============================
    // TEST 1: SUCCESSFUL COMMIT
    // ==============================

    @Test
    void shouldPublishEventAfterSuccessfulCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            assertTrue(
                TransactionSynchronizationManager
                    .isActualTransactionActive()
            );

            eventPublisher.publishEvent(
                createEvent()
            );
        });

        verify(
            realtimePublisher,
            timeout(5000).times(1)
        ).publishOrderBook(

            eq(symbol),

            any()
        );
    }


    // ==============================
    // TEST 2: TRANSACTION ROLLBACK
    // ==============================

    @Test
    void shouldNotPublishEventAfterRollback() {

        transactionTemplate.executeWithoutResult(status -> {

            assertTrue(
                TransactionSynchronizationManager
                    .isActualTransactionActive()
            );

            eventPublisher.publishEvent(
                createEvent()
            );

            status.setRollbackOnly();
        });

        verify(
            realtimePublisher,
            after(1500).never()
        ).publishOrderBook(

            anyString(),

            any()
        );

        verifyNoInteractions(realtimePublisher);
    }


    // ==============================
    // TEST 3: NO PREMATURE EVENT
    // ==============================

    @Test
    void shouldNotPublishEventBeforeCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishEvent(
                createEvent()
            );

            verify(
                realtimePublisher,
                after(1000).never()
            ).publishOrderBook(

                anyString(),

                any()
            );
        });

        verify(
            realtimePublisher,
            timeout(5000).times(1)
        ).publishOrderBook(

            eq(symbol),

            any()
        );
    }


    // ==============================
    // TEST 4: NO ACTIVE TRANSACTION
    // ==============================

    @Test
    void shouldIgnoreEventOutsideTransaction() {

        assertFalse(
            TransactionSynchronizationManager
                .isActualTransactionActive()
        );

        eventPublisher.publishEvent(
            createEvent()
        );

        verify(
            realtimePublisher,
            after(1500).never()
        ).publishOrderBook(

            anyString(),

            any()
        );

        verifyNoInteractions(realtimePublisher);
    }


    // ==============================
    // TEST 5: EXCEPTION ROLLBACK
    // ==============================

    @Test
    void shouldNotPublishEventWhenTransactionThrowsException() {

        IllegalStateException exception = assertThrows(

            IllegalStateException.class,

            () -> transactionTemplate.executeWithoutResult(status -> {

                eventPublisher.publishEvent(
                    createEvent()
                );

                throw new IllegalStateException(
                    "Simulated transaction failure"
                );
            })
        );

        assertEquals(
            "Simulated transaction failure",
            exception.getMessage()
        );

        verify(
            realtimePublisher,
            after(1500).never()
        ).publishOrderBook(

            anyString(),

            any()
        );

        verifyNoInteractions(realtimePublisher);
    }
}