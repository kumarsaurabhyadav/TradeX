package com.tradex.exchange.realtime.config;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Configuration;

import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;

import org.springframework.web.socket.config.annotation
    .EnableWebSocketMessageBroker;

import org.springframework.web.socket.config.annotation
    .StompEndpointRegistry;

import org.springframework.web.socket.config.annotation
    .WebSocketMessageBrokerConfigurer;

import org.springframework.web.socket.config.annotation
    .WebSocketTransportRegistration;

import com.tradex.exchange.realtime.security
    .WebSocketAuthInterceptor;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthInterceptor authInterceptor;

    @Value("${tradex.websocket.allowed-origins:http://localhost:3000,http://localhost:5173}")
    private String[] allowedOrigins;


    @Override
    public void configureMessageBroker(
        MessageBrokerRegistry registry
    ) {

        registry.enableSimpleBroker(

            "/topic",

            "/queue"
        );

        registry.setApplicationDestinationPrefixes(
            "/app"
        );

        registry.setUserDestinationPrefix(
            "/user"
        );

        registry.setPreservePublishOrder(true);
    }


    @Override
    public void registerStompEndpoints(
        StompEndpointRegistry registry
    ) {

        registry.addEndpoint("/ws")

            .setAllowedOrigins(allowedOrigins);
    }


    @Override
    public void configureClientInboundChannel(
        ChannelRegistration registration
    ) {

        registration.interceptors(authInterceptor);
    }


    @Override
    public void configureWebSocketTransport(
        WebSocketTransportRegistration registration
    ) {

        registration.setMessageSizeLimit(
            64 * 1024
        );

        registration.setSendBufferSizeLimit(
            512 * 1024
        );

        registration.setSendTimeLimit(
            10_000
        );

        registration.setTimeToFirstMessage(
            15_000
        );
    }
}