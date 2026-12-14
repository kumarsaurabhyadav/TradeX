package com.tradex.exchange.realtime.security;

import java.security.Principal;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication
    .UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.tradex.exchange.security.CustomUserDetailsService;
import com.tradex.exchange.security.JwtService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor
        implements ChannelInterceptor {

    private final JwtService jwtService;

    private final CustomUserDetailsService userDetailsService;


    @Override
    public Message<?> preSend(

        Message<?> message,

        MessageChannel channel

    ) {

        StompHeaderAccessor accessor =
            MessageHeaderAccessor.getAccessor(
                message,
                StompHeaderAccessor.class
            );

        if (accessor == null) {

            return message;
        }

        StompCommand command = accessor.getCommand();

        if (command == null) {

            return message;
        }

        switch (command) {

            case CONNECT, STOMP ->
                authenticateConnection(accessor);

            case SUBSCRIBE ->
                authorizeSubscription(accessor);

            case SEND ->
                throw new AccessDeniedException(
                    "Client message publishing is not allowed"
                );

            case UNSUBSCRIBE, DISCONNECT -> {
                // Allowed lifecycle operations
            }

            default ->
                throw new AccessDeniedException(
                    "Unsupported STOMP command"
                );
        }

        return message;
    }


    // ==============================
    // AUTHENTICATE CONNECTION
    // ==============================

    private void authenticateConnection(
        StompHeaderAccessor accessor
    ) {

        String authorization =
            accessor.getFirstNativeHeader(
                "Authorization"
            );

        // Anonymous public market connection
        if (authorization == null) {

            return;
        }

        if (!authorization.startsWith("Bearer ")) {

            throw new AccessDeniedException(
                "Invalid authorization header"
            );
        }

        String token = authorization.substring(7);

        try {

            String email =
                jwtService.extractUsername(token);

            UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

            if (
    !userDetails.isEnabled() ||

    !userDetails.isAccountNonLocked() ||

    !userDetails.isAccountNonExpired() ||

    !userDetails.isCredentialsNonExpired()
) {

    throw new AccessDeniedException(
        "Account is not active"
    );
}    

            if (!jwtService.isTokenValid(
                    token,
                    userDetails
                )) {

                throw new AccessDeniedException(
                    "Invalid or expired token"
                );
            }

            Authentication authentication =
                new UsernamePasswordAuthenticationToken(

                    userDetails,

                    null,

                    userDetails.getAuthorities()
                );

            accessor.setUser(authentication);

        } catch (RuntimeException exception) {

            throw new AccessDeniedException(
                "WebSocket authentication failed"
            );
        }
    }


    // ==============================
    // AUTHORIZE SUBSCRIPTIONS
    // ==============================

    private void authorizeSubscription(
    StompHeaderAccessor accessor
) {

    String destination =
        accessor.getDestination();

    if (destination == null) {

        throw new AccessDeniedException(
            "Subscription destination is required"
        );
    }

    // Public simulated market subscriptions
    if (destination.matches(
        "^/topic/market/[A-Z0-9._&-]{1,20}/"
        + "(price|orderbook|trades)$"
    )) {

        return;
    }

    // Authenticated Angel One market data
    if (destination.matches(
        "^/topic/marketdata/NSE/[0-9]{1,25}$"
    )) {

        validateMarketDataAccess(
            accessor.getUser()
        );

        return;
    }

    // Private trader subscriptions
    if (
        destination.equals("/user/queue/orders") ||

        destination.equals("/user/queue/wallet") ||

        destination.equals("/user/queue/portfolio")
    ) {

        validateTrader(accessor.getUser());

        return;
    }

    throw new AccessDeniedException(
        "Subscription destination is not allowed"
    );
}

private void validateMarketDataAccess(
    Principal principal
) {

    if (!(principal instanceof Authentication auth)) {

        throw new AccessDeniedException(
            "Authentication required"
        );
    }

    if (!auth.isAuthenticated()) {

        throw new AccessDeniedException(
            "Authentication required"
        );
    }

    validateActiveAccount(auth);

    boolean hasAccess = auth.getAuthorities()

        .stream()

        .anyMatch(authority ->

            authority.getAuthority().equals("ROLE_ADMIN") ||

            authority.getAuthority().equals("ROLE_TRADER")
        );

    if (!hasAccess) {

        throw new AccessDeniedException(
            "Market data access denied"
        );
    }
}

    // ==============================
    // VALIDATE TRADER
    // ==============================

    private void validateTrader(Principal principal) {

        if (!(principal instanceof Authentication auth)) {

            throw new AccessDeniedException(
                "Authentication required"
            );
        }

        if (!auth.isAuthenticated()) {

            throw new AccessDeniedException(
                "Authentication required"
            );
        }

            validateActiveAccount(auth);

        boolean isTrader = auth.getAuthorities()
            .stream()
            .anyMatch(authority ->
                authority.getAuthority()
                    .equals("ROLE_TRADER")
            );

        if (!isTrader) {

            throw new AccessDeniedException(
                "Trader access required"
            );
        }
    }


    private void validateActiveAccount(
        Authentication authentication
    ) {

        try {

            UserDetails userDetails =
                userDetailsService.loadUserByUsername(
                    authentication.getName()
                );

            if (
                !userDetails.isEnabled() ||
                !userDetails.isAccountNonLocked() ||
                !userDetails.isAccountNonExpired() ||
                !userDetails.isCredentialsNonExpired()
            ) {

                throw new AccessDeniedException(
                    "Account is not active"
                );
            }

        } catch (RuntimeException exception) {

            throw new AccessDeniedException(
                "Account is not active"
            );
        }

    }
}