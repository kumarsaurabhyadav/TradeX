package com.tradex.exchange.marketdata.websocket;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.tradex.exchange.marketdata.model.MarketTick;

@Component
public class MarketTickDecoder {

    private static final int LTP_PACKET_SIZE = 51;

    private static final int LTP_MODE = 1;

    private static final int NSE_EXCHANGE = 1;

    public Optional<MarketTick> decode(byte[] packet) {

        if (packet == null || packet.length != LTP_PACKET_SIZE) {
            return Optional.empty();
        }

        ByteBuffer buffer = ByteBuffer
            .wrap(packet)
            .order(ByteOrder.LITTLE_ENDIAN);

        int subscriptionMode =
            Byte.toUnsignedInt(buffer.get(0));

        int exchangeType =
            Byte.toUnsignedInt(buffer.get(1));

        if (subscriptionMode != LTP_MODE ||
            exchangeType != NSE_EXCHANGE) {

            return Optional.empty();
        }

        byte[] tokenBytes = new byte[25];

        buffer.position(2);

        buffer.get(tokenBytes);

        String token = new String(
            tokenBytes,
            StandardCharsets.UTF_8
        );

        int nullIndex = token.indexOf('\0');

        if (nullIndex >= 0) {

            token = token.substring(0, nullIndex);
        }

        token = token.trim();

        long exchangeTimestamp = buffer.getLong(35);

        long rawPrice = buffer.getLong(43);

        if (
            token.isBlank() ||
            exchangeTimestamp <= 0 ||
            rawPrice < 0
        ) {

            return Optional.empty();
        }

        BigDecimal lastTradedPrice =
            BigDecimal.valueOf(rawPrice, 2);

        MarketTick tick = new MarketTick(

            "NSE",

            token,

            lastTradedPrice,

            Instant.ofEpochMilli(exchangeTimestamp),

            Instant.now()
        );

        return Optional.of(tick);
    }
}