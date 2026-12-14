package com.tradex.exchange.papertrading.event;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito
    .verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.tradex.exchange.papertrading.service.PaperTradingEventPublisher;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;


@SpringBootTest
@ActiveProfiles("test")
class PaperTradingEventIntegrationTest {

    private static final Long USER_ID = 900001L;

    private static final Long ORDER_ID = 900002L;

    private static final Long STOCK_ID = 900003L;

    private static final String EMAIL =
        "paper-event-test@example.com";

    private static final String DESTINATION =
        "/queue/orders";


    @Autowired
    private PaperTradingEventPublisher eventPublisher;


    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;


    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;


    @MockitoBean
    private UserRepository userRepository;


    @MockitoBean
    private StockRepository stockRepository;


    private TransactionTemplate transactionTemplate;


    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
            new TransactionTemplate(transactionManager);

        jdbcTemplate.update(
            """
            INSERT INTO users (
                id,
                full_name,
                email,
                password_hash,
                role,
                status
            )
            VALUES (?, ?, ?, ?, 'TRADER', 'ACTIVE')
            ON CONFLICT (id) DO UPDATE
            SET email = EXCLUDED.email
            """,
            USER_ID,
            "Paper Event Test",
            EMAIL,
            "test-password"
        );

        User user = mock(User.class);

        Stock stock = mock(Stock.class);

        when(user.getEmail())
            .thenReturn(EMAIL);

        when(user.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        when(stock.getSymbol())
            .thenReturn("INFY");

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(stockRepository.findById(STOCK_ID))
            .thenReturn(Optional.of(stock));
    }


    @AfterEach
    void tearDown() {

        jdbcTemplate.update(
            "DELETE FROM users WHERE id = ?",
            USER_ID
        );

    }


    // ==========================================
    // TEST 1: ORDER PLACED AFTER COMMIT
    // ==========================================

    @Test
    void shouldPublishOrderPlacedAfterCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishOrderPlaced(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            );

        });

        verify(
            messagingTemplate,
            timeout(5000).times(1)
        ).convertAndSendToUser(
            eq(EMAIL),
            eq(DESTINATION),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 2: ORDER EXECUTED AFTER COMMIT
    // ==========================================

    @Test
    void shouldPublishOrderExecutedAfterCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishOrderExecuted(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            );

        });

        verify(
            messagingTemplate,
            timeout(5000).times(1)
        ).convertAndSendToUser(
            eq(EMAIL),
            eq(DESTINATION),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 3: ORDER CANCELLED AFTER COMMIT
    // ==========================================

    @Test
    void shouldPublishOrderCancelledAfterCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishOrderCancelled(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            );

        });

        verify(
            messagingTemplate,
            timeout(5000).times(1)
        ).convertAndSendToUser(
            eq(EMAIL),
            eq(DESTINATION),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 4: NO NOTIFICATION BEFORE COMMIT
    // ==========================================

    @Test
    void shouldNotPublishBeforeCommit() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishOrderExecuted(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            );

            verify(
                messagingTemplate,
                after(1000).never()
            ).convertAndSendToUser(
                anyString(),
                anyString(),
                any(Object.class)
            );

        });

        verify(
            messagingTemplate,
            timeout(5000).times(1)
        ).convertAndSendToUser(
            eq(EMAIL),
            eq(DESTINATION),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 5: ROLLBACK PROTECTION
    // ==========================================

    @Test
    void shouldNotPublishAfterRollback() {

        transactionTemplate.executeWithoutResult(status -> {

            eventPublisher.publishOrderExecuted(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            );

            status.setRollbackOnly();

        });

        verify(
            messagingTemplate,
            after(1500).never()
        ).convertAndSendToUser(
            anyString(),
            anyString(),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 6: EXCEPTION ROLLBACK
    // ==========================================

    @Test
    void shouldNotPublishWhenTransactionFails() {

        assertThrows(

            IllegalStateException.class,

            () -> transactionTemplate.executeWithoutResult(status -> {

                eventPublisher.publishOrderPlaced(
                    USER_ID,
                    ORDER_ID,
                    STOCK_ID
                );

                throw new IllegalStateException(
                    "Simulated settlement failure"
                );

            })
        );

        verify(
            messagingTemplate,
            after(1500).never()
        ).convertAndSendToUser(
            anyString(),
            anyString(),
            any(Object.class)
        );
    }


    // ==========================================
    // TEST 7: PUBLISHER REQUIRES TRANSACTION
    // ==========================================

    @Test
    void shouldRejectPublishingOutsideTransaction() {

        assertThrows(

            IllegalStateException.class,

            () -> eventPublisher.publishOrderExecuted(
                USER_ID,
                ORDER_ID,
                STOCK_ID
            )
        );

        verifyNoInteractions(messagingTemplate);
    }


    // ==========================================
    // TEST 8: RAW EVENT OUTSIDE TRANSACTION
    // ==========================================

    @Test
    void shouldIgnoreRawEventOutsideTransaction() {

        PaperTradingEvent event =
            PaperTradingEvent.create(

                PaperTradingEventType.ORDER_EXECUTED,

                USER_ID,

                ORDER_ID,

                STOCK_ID
            );

        applicationEventPublisher.publishEvent(event);

        verify(
            messagingTemplate,
            after(1500).never()
        ).convertAndSendToUser(
            anyString(),
            anyString(),
            any(Object.class)
        );
    }
}