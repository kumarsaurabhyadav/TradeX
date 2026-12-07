package com.tradex.exchange.marketdata.websocket;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import com.tradex.exchange.marketdata.model.MarketTick;

class MarketTickDecoderTest {

    private final MarketTickDecoder decoder =
        new MarketTickDecoder();

    @Test
    void shouldDecodeValidLtpPacket() {

        long timestamp = 1760000000000L;

        ByteBuffer packet = ByteBuffer

            .allocate(51)

            .order(ByteOrder.LITTLE_ENDIAN);

        packet.put(0, (byte) 1);

        packet.put(1, (byte) 1);

        packet.position(2);

        packet.put(
            "2885".getBytes(StandardCharsets.UTF_8)
        );

        packet.putLong(27, 1001L);

        packet.putLong(35, timestamp);

        packet.putLong(43, 139620L);

        MarketTick tick = decoder.decode(packet.array())

            .orElseThrow();

        assertEquals("NSE", tick.exchange());

        assertEquals("2885", tick.symbolToken());

        assertEquals(
            new BigDecimal("1396.20"),
            tick.lastTradedPrice()
        );

        assertEquals(
            Instant.ofEpochMilli(timestamp),
            tick.exchangeTimestamp()
        );
    }

    @Test
    void shouldRejectInvalidPacketSize() {

        assertTrue(
            decoder.decode(new byte[20]).isEmpty()
        );
    }

    @Test
    void shouldRejectNullPacket() {

        assertTrue(
            decoder.decode(null).isEmpty()
        );
    }

    @Test
    void shouldRejectUnsupportedMode() {

        byte[] packet = new byte[51];

        packet[0] = 2;

        packet[1] = 1;

        assertTrue(
            decoder.decode(packet).isEmpty()
        );
    }

    @Test
    void shouldRejectUnsupportedExchange() {

        byte[] packet = new byte[51];

        packet[0] = 1;

        packet[1] = 3;

        assertTrue(
            decoder.decode(packet).isEmpty()
        );
    }

    @Test
    void shouldRejectHeartbeatPacket() {

        assertTrue(
            decoder.decode(
                "pong".getBytes(StandardCharsets.UTF_8)
            ).isEmpty()
        );
    }
}