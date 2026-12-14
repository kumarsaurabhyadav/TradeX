package com.tradex.exchange.papertrading.event;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers
    .any;
import static org.mockito.ArgumentMatchers
    .argThat;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.tradex.exchange.papertrading.dto.PaperTradingNotification;
import com.tradex.exchange.papertrading.service.PaperTradingEventListener;
import com.tradex.exchange.stock.model.Stock;
import com.tradex.exchange.stock.repository.StockRepository;
import com.tradex.exchange.user.model.User;
import com.tradex.exchange.user.model.UserStatus;
import com.tradex.exchange.user.repository.UserRepository;


@ExtendWith(MockitoExtension.class)
class PaperTradingEventListenerTest {

    private static final Long USER_ID = 101L;

    private static final Long ORDER_ID = 201L;

    private static final Long STOCK_ID = 301L;

    private static final String USER_EMAIL =
        "trader@example.com";


    @Mock
    private SimpMessagingTemplate messagingTemplate;


    @Mock
    private UserRepository userRepository;


    @Mock
    private StockRepository stockRepository;


    @InjectMocks
    private PaperTradingEventListener listener;


    private User user;

    private Stock stock;


    @BeforeEach
    void setUp() {

        user = mock(User.class);

        stock = mock(Stock.class);
    }


    // ==========================================
    // CREATE EVENT
    // ==========================================

    private PaperTradingEvent createEvent(
        PaperTradingEventType eventType
    ) {

        return PaperTradingEvent.create(

            eventType,

            USER_ID,

            ORDER_ID,

            STOCK_ID
        );
    }


    // ==========================================
    // MOCK VALID USER AND STOCK
    // ==========================================

    private void mockValidEntities() {

        when(user.getEmail())
            .thenReturn(USER_EMAIL);

        when(user.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        when(stock.getSymbol())
            .thenReturn("INFY");

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(stockRepository.findById(STOCK_ID))
            .thenReturn(Optional.of(stock));
    }


    // ==========================================
    // TEST 1: CORRECT PRIVATE DESTINATION
    // ==========================================

    @Test
    void shouldSendNotificationOnlyToOrderOwner() {

        mockValidEntities();

        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_EXECUTED
            )
        );

        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            any(Object.class)
        );

        verifyNoMoreInteractions(messagingTemplate);
    }


    // ==========================================
    // TEST 2: NOTIFICATION PAYLOAD
    // ==========================================

    @Test
    void shouldCreateCorrectNotificationPayload() {

        mockValidEntities();

        PaperTradingEvent event = createEvent(
            PaperTradingEventType.ORDER_EXECUTED
        );

        listener.handlePaperTradingEvent(event);


        ArgumentCaptor<PaperTradingNotification> captor =

            ArgumentCaptor.forClass(
                PaperTradingNotification.class
            );


        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            captor.capture()
        );


        PaperTradingNotification notification =
            captor.getValue();


        assertEquals(
            event.eventId(),
            notification.eventId()
        );

        assertEquals(
            "PAPER_TRADING",
            notification.source()
        );

        assertEquals(
            PaperTradingEventType.ORDER_EXECUTED,
            notification.eventType()
        );

        assertEquals(
            ORDER_ID,
            notification.orderId()
        );

        assertEquals(
            STOCK_ID,
            notification.stockId()
        );

        assertEquals(
            "INFY",
            notification.symbol()
        );

        assertTrue(
            notification.refreshRequired()
        );

        assertEquals(
            event.occurredAt(),
            notification.occurredAt()
        );

        assertNotNull(
            notification.publishedAt()
        );

        assertTrue(
            notification.message().contains("executed")
        );
    }


    // ==========================================
    // TEST 3: ORDER PLACED MESSAGE
    // ==========================================

    @Test
    void shouldCreateOrderPlacedMessage() {

        mockValidEntities();

        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_PLACED
            )
        );

        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            argThat(payload ->

                payload instanceof PaperTradingNotification notification

                &&

                notification.eventType()
                    == PaperTradingEventType.ORDER_PLACED

                &&

                notification.message().contains("placed")
            )
        );
    }


    // ==========================================
    // TEST 4: ORDER CANCELLED MESSAGE
    // ==========================================

    @Test
    void shouldCreateOrderCancelledMessage() {

        mockValidEntities();

        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_CANCELLED
            )
        );

        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            argThat(payload ->

                payload instanceof PaperTradingNotification notification

                &&

                notification.eventType()
                    == PaperTradingEventType.ORDER_CANCELLED

                &&

                notification.message().contains("cancelled")
            )
        );
    }


    // ==========================================
    // TEST 5: USER NOT FOUND
    // ==========================================

    @Test
    void shouldSkipNotificationWhenUserDoesNotExist() {

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.empty());

        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_EXECUTED
            )
        );

        verifyNoInteractions(messagingTemplate);

        verifyNoInteractions(stockRepository);
    }


    // ==========================================
    // TEST 6: STOCK NOT FOUND
    // ==========================================

    @Test
    void shouldHandleMissingStockGracefully() {

        when(user.getEmail())
            .thenReturn(USER_EMAIL);

        when(user.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(stockRepository.findById(STOCK_ID))
            .thenReturn(Optional.empty());

        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_EXECUTED
            )
        );

        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            argThat(payload ->

                payload instanceof PaperTradingNotification notification

                &&

                "UNKNOWN".equals(notification.symbol())
            )
        );
    }


    @Test
    void shouldSkipNotificationForSuspendedUser() {

        when(user.getStatus())
            .thenReturn(UserStatus.SUSPENDED);

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        listener.handlePaperTradingEvent(
            createEvent(
                PaperTradingEventType.ORDER_EXECUTED
            )
        );

        verifyNoInteractions(messagingTemplate);

    }


    // ==========================================
    // TEST 7: WEBSOCKET DELIVERY FAILURE
    // ==========================================

    @Test
    void shouldHandleMessagingFailureGracefully() {

        mockValidEntities();

        doThrow(

            new IllegalStateException(
                "WebSocket unavailable"
            )

        ).when(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            any(Object.class)
        );


        assertDoesNotThrow(() ->

            listener.handlePaperTradingEvent(

                createEvent(
                    PaperTradingEventType.ORDER_EXECUTED
                )
            )
        );
    }


    // ==========================================
    // TEST 8: DIFFERENT USER ROUTING
    // ==========================================

    @Test
    void shouldRouteDifferentUsersSeparately() {

        Long secondUserId = 102L;

        User secondUser = mock(User.class);

        when(user.getEmail())
            .thenReturn(USER_EMAIL);

        when(user.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        when(secondUser.getEmail())
            .thenReturn("second-trader@example.com");

        when(secondUser.getStatus())
            .thenReturn(UserStatus.ACTIVE);

        when(userRepository.findById(USER_ID))
            .thenReturn(Optional.of(user));

        when(userRepository.findById(secondUserId))
            .thenReturn(Optional.of(secondUser));

        when(stockRepository.findById(STOCK_ID))
            .thenReturn(Optional.of(stock));

        when(stock.getSymbol())
            .thenReturn("INFY");


        listener.handlePaperTradingEvent(

            createEvent(
                PaperTradingEventType.ORDER_EXECUTED
            )
        );


        listener.handlePaperTradingEvent(

            PaperTradingEvent.create(

                PaperTradingEventType.ORDER_CANCELLED,

                secondUserId,

                202L,

                STOCK_ID
            )
        );


        verify(messagingTemplate).convertAndSendToUser(

            eq(USER_EMAIL),

            eq("/queue/orders"),

            argThat(payload ->

                payload instanceof PaperTradingNotification notification

                &&

                ORDER_ID.equals(notification.orderId())
            )
        );


        verify(messagingTemplate).convertAndSendToUser(

            eq("second-trader@example.com"),

            eq("/queue/orders"),

            argThat(payload ->

                payload instanceof PaperTradingNotification notification

                &&

                Long.valueOf(202L).equals(notification.orderId())
            )
        );

        verifyNoMoreInteractions(messagingTemplate);
    }
}