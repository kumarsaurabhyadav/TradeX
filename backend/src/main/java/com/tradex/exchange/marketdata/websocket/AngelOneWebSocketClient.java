package com.tradex.exchange.marketdata.websocket;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import com.tradex.exchange.marketdata.config.AngelOneConfig;
import com.tradex.exchange.marketdata.dto.AngelOneSession;
import com.tradex.exchange.marketdata.service.AngelOneAuthService;
import com.tradex.exchange.marketdata.service.MarketDataCache;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AngelOneWebSocketClient {

    private final AngelOneConfig config;

    private final AngelOneAuthService authService;

    private final MarketTickDecoder decoder;

    private final MarketDataCache marketDataCache;

    private final HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor();

    private final Set<String> subscribedTokens =
        ConcurrentHashMap.newKeySet();

    private volatile WebSocket webSocket;

    private volatile boolean connected = false;

    private volatile boolean running = false;

    private volatile Instant lastPong;

    private volatile Instant connectedAt;

    private volatile int reconnectAttempts = 0;

    private static final int MAX_RECONNECT_ATTEMPTS = 5;

    private static final int MAX_SUBSCRIPTIONS = 100;

    private static final int SUBSCRIBE_ACTION = 1;

    private static final int UNSUBSCRIBE_ACTION = 2;

    @PostConstruct
    public void initialize() {

        scheduler.scheduleWithFixedDelay(
            this::maintainConnection,
            10,
            10,
            TimeUnit.SECONDS
        );
    }

    public synchronized void connect() {

        if (connected) {
            return;
        }

        running = true;

        reconnectAttempts = 0;

        openConnection();
    }

    private synchronized void openConnection() {

        if (!running || connected) {
            return;
        }

        try {

        AngelOneSession session =
            authService.getSession();

        log.info("Connecting to Angel One market stream");

            webSocket = httpClient.newWebSocketBuilder()

                .connectTimeout(Duration.ofSeconds(10))

                .header(
                    "Authorization",
                    session.jwtToken()
                )

                .header(
                    "x-api-key",
                    config.getApiKey()
                )

                .header(
                    "x-client-code",
                    config.getClientCode()
                )

                .header(
                    "x-feed-token",
                    session.feedToken()
                )

                .buildAsync(
                    URI.create(config.getWebsocketUrl()),
                    new MarketDataListener()
                )

                .join();

            connected = true;

            connectedAt = Instant.now();

            lastPong = Instant.now();

            log.info("Angel One WebSocket connected");

            for (String token : subscribedTokens) {

                sendSubscription(SUBSCRIBE_ACTION, token);
            }

        } catch (RuntimeException exception) {

            closeCurrentSocket();

            log.warn("Angel One WebSocket connection failed");

            throw new IllegalStateException(
                "Unable to connect to Angel One market stream"
            );
        }
    }

    public synchronized void subscribe(String token) {

        validateToken(token);

        if (!running || !connected) {

            throw new IllegalStateException(
                "Market stream is not connected"
            );
        }

        if (subscribedTokens.contains(token)) {
            return;
        }

        if (subscribedTokens.size() >= MAX_SUBSCRIPTIONS) {

            throw new IllegalStateException(
                "Maximum subscription limit reached"
            );
        }

        subscribedTokens.add(token);

        try {

            sendSubscription(SUBSCRIBE_ACTION, token);

        } catch (RuntimeException exception) {

            subscribedTokens.remove(token);

            closeCurrentSocket();

            throw new IllegalStateException(
                "Unable to send subscription"
            );
        }

        log.info("Subscription requested for token {}", token);
    }

    public synchronized void unsubscribe(String token) {

    validateToken(token);

    if (!subscribedTokens.contains(token)) {
        return;
    }

    subscribedTokens.remove(token);

    marketDataCache.remove("NSE", token);

    if (connected) {

        try {

            sendSubscription(
                UNSUBSCRIBE_ACTION,
                token
            );

        } catch (RuntimeException exception) {

            closeCurrentSocket();

            log.warn(
                "Unable to unsubscribe token {}",
                token
            );

            throw new IllegalStateException(
                "Unable to send unsubscription"
            );
        }
    }

    log.info(
        "Unsubscription requested for token {}",
        token
    );
}

    private void sendSubscription(int action, String token) {

        validateToken(token);

        String correlationId = UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 10);

        String request = """
            {
                "correlationID": "%s",
                "action": %d,
                "params": {
                    "mode": 1,
                    "tokenList": [
                        {
                            "exchangeType": 1,
                            "tokens": ["%s"]
                        }
                    ]
                }
            }
            """.formatted(
                correlationId,
                action,
                token
            );

        webSocket.sendText(request, true)

            .orTimeout(5, TimeUnit.SECONDS)

            .join();
    }

    private void validateToken(String token) {

        if (token == null || !token.matches("[0-9]{1,25}")) {

            throw new IllegalArgumentException(
                "Invalid NSE instrument token"
            );
        }
    }

    private synchronized void maintainConnection() {

        if (!running) {
            return;
        }

        try {

            if (connected && webSocket != null) {

                if (
                    lastPong != null &&
                    Duration.between(lastPong, Instant.now())
                        .getSeconds() > 60
                ) {

                    log.warn("Market stream heartbeat expired");

                    closeCurrentSocket();

                    return;
                }

                webSocket.sendText("ping", true)

                    .orTimeout(5, TimeUnit.SECONDS)

                    .join();

                return;
            }

            if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {

                running = false;

                log.warn("Market stream reconnect limit reached");

                return;
            }

            reconnectAttempts++;

            log.info(
                "Market stream reconnect attempt {}",
                reconnectAttempts
            );

            openConnection();

        } catch (Exception exception) {

            closeCurrentSocket();

            log.warn("Market stream maintenance failed");
        }
    }

    private void closeCurrentSocket() {

        WebSocket socket = webSocket;

        webSocket = null;

        connected = false;

        if (socket != null) {

            socket.abort();
        }
    }

    public synchronized void disconnect() {

        running = false;

        closeCurrentSocket();

        subscribedTokens.clear();

        marketDataCache.clear();

        connectedAt = null;

        lastPong = null;

        reconnectAttempts = 0;

        log.info("Angel One WebSocket disconnected");
    }

    public synchronized Map<String, Object> getStatus() {

        return Map.of(

            "connected", connected,

            "running", running,

            "subscriptionCount", subscribedTokens.size(),

            "subscribedTokens", Set.copyOf(subscribedTokens),

            "cachedTicks", marketDataCache.size(),

            "reconnectAttempts", reconnectAttempts,

            "connectedAt",
                connectedAt == null ? "" : connectedAt.toString(),

            "lastPong",
                lastPong == null ? "" : lastPong.toString()
        );
    }

    @PreDestroy
    public void shutdown() {

        disconnect();

        scheduler.shutdownNow();
    }

    private class MarketDataListener
        implements WebSocket.Listener {

        private final ByteArrayOutputStream binaryBuffer =
            new ByteArrayOutputStream();

        private final StringBuilder textBuffer =
            new StringBuilder();

        @Override
        public void onOpen(WebSocket socket) {

            socket.request(1);
        }

        @Override
        public CompletionStage<?> onBinary(

            WebSocket socket,

            ByteBuffer data,

            boolean last

        ) {

            try {

                if (binaryBuffer.size() + data.remaining() > 4096) {

                    binaryBuffer.reset();

                    return null;
                }

                byte[] bytes = new byte[data.remaining()];

                data.get(bytes);

                binaryBuffer.writeBytes(bytes);

                if (last) {

                    byte[] packet =
                        binaryBuffer.toByteArray();

                    binaryBuffer.reset();

                    if (packet.length == 4 &&
                        "pong".equals(new String(
                            packet,
                            StandardCharsets.UTF_8
                        ))) {

                        lastPong = Instant.now();

                        reconnectAttempts = 0;

                    } else {

                        decoder.decode(packet)

                            .filter(tick ->
                            running &&
                            connected &&
                            webSocket == socket &&
                            subscribedTokens.contains(
                            tick.symbolToken()
                        )
                        )

                            .ifPresent(marketDataCache::update);
                    }
                }

            } catch (Exception exception) {

                binaryBuffer.reset();

                log.warn("Unable to process market tick");

            } finally {

                socket.request(1);
            }

            return null;
        }

        @Override
        public CompletionStage<?> onText(

            WebSocket socket,

            CharSequence data,

            boolean last

        ) {

            try {

                textBuffer.append(data);

                if (textBuffer.length() > 4096) {

                    textBuffer.setLength(0);

                    return null;
                }

                if (last) {

                    String message = textBuffer.toString();

                    textBuffer.setLength(0);

                    if ("pong".equalsIgnoreCase(message.trim())) {

                        lastPong = Instant.now();

                        reconnectAttempts = 0;

                    } else {

                        log.warn(
                            "Received non-heartbeat market stream response"
                        );
                    }
                }

            } finally {

                socket.request(1);
            }

            return null;
        }

        @Override
        public CompletionStage<?> onClose(

            WebSocket socket,

            int statusCode,

            String reason

        ) {

            if (webSocket == socket) {

                connected = false;
            }

            log.info(
                "Market stream closed with code {}",
                statusCode
            );

            return null;
        }

        @Override
        public void onError(

            WebSocket socket,

            Throwable error

        ) {

            if (webSocket == socket) {

                connected = false;
            }

            log.warn("Market stream connection error");
        }
    }
}