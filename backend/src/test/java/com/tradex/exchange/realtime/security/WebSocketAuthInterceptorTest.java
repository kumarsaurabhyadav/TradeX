package com.tradex.exchange.realtime.security;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp
    .StompCommand;
import org.springframework.messaging.simp.stomp
    .StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import com.tradex.exchange.security.CustomUserDetailsService;
import com.tradex.exchange.security.JwtService;

class WebSocketAuthInterceptorTest {

    private WebSocketAuthInterceptor interceptor;

    private MessageChannel channel;

    private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {

        JwtService jwtService =
            mock(JwtService.class);

        userDetailsService =
            mock(CustomUserDetailsService.class);

        channel = mock(MessageChannel.class);

        interceptor = new WebSocketAuthInterceptor(
            jwtService,
            userDetailsService
        );

        UserDetails activeUser = User
            .withUsername("test@example.com")
            .password("password")
            .roles("TRADER")
            .build();

        when(userDetailsService.loadUserByUsername(
            "test@example.com"
        )).thenReturn(activeUser);
    }

    @Test
    void shouldAllowAnonymousPublicMarketSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/market/RELIANCE/price",

            null
        );

        assertDoesNotThrow(() ->
            interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectAnonymousRealMarketSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/NSE/2885",

            null
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldAllowTraderRealMarketSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/NSE/2885",

            "ROLE_TRADER"
        );

        assertDoesNotThrow(() ->
            interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldAllowAdminRealMarketSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/NSE/2885",

            "ROLE_ADMIN"
        );

        assertDoesNotThrow(() ->
            interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectUnauthorizedRole() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/NSE/2885",

            "ROLE_GUEST"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectClientPublishing() {

        Message<?> message = createMessage(

            StompCommand.SEND,

            "/topic/marketdata/NSE/2885",

            "ROLE_TRADER"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectUnknownDestination() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/unknown",

            "ROLE_TRADER"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldAllowPrivateTraderSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/user/queue/wallet",

            "ROLE_TRADER"
        );

        assertDoesNotThrow(() ->
            interceptor.preSend(message, channel)
        );
    }


    @Test
    void shouldRejectSuspendedTraderPrivateSubscription() {

        UserDetails suspendedUser = User
            .withUsername("test@example.com")
            .password("password")
            .roles("TRADER")
            .disabled(true)
            .build();

        when(userDetailsService.loadUserByUsername(
            "test@example.com"
        )).thenReturn(suspendedUser);

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/user/queue/wallet",

            "ROLE_TRADER"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );

    }

    @Test
    void shouldRejectAnonymousPrivateSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/user/queue/wallet",

            null
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectAdminPrivateTraderSubscription() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/user/queue/wallet",

            "ROLE_ADMIN"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectInvalidInstrumentToken() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/NSE/INVALID",

            "ROLE_TRADER"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    @Test
    void shouldRejectUnsupportedExchange() {

        Message<?> message = createMessage(

            StompCommand.SUBSCRIBE,

            "/topic/marketdata/BSE/2885",

            "ROLE_TRADER"
        );

        assertThrows(
            AccessDeniedException.class,
            () -> interceptor.preSend(message, channel)
        );
    }

    private Message<?> createMessage(

        StompCommand command,

        String destination,

        String role

    ) {

        StompHeaderAccessor accessor =
            StompHeaderAccessor.create(command);

        accessor.setDestination(destination);

        accessor.setSessionId("test-session");

        if (role != null) {

            accessor.setUser(

                new UsernamePasswordAuthenticationToken(

                    "test@example.com",

                    null,

                    List.of(
                        new SimpleGrantedAuthority(role)
                    )
                )
            );
        }

        accessor.setLeaveMutable(true);

        return MessageBuilder.createMessage(

            new byte[0],

            accessor.getMessageHeaders()
        );
    }
}