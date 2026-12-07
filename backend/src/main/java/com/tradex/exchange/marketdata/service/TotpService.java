package com.tradex.exchange.marketdata.service;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Service;

@Service
public class TotpService {

    private static final String BASE32 =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public String generateTotp(String secret) {

        try {

            byte[] key = decodeBase32(secret);

            long timeWindow =
                Instant.now().getEpochSecond() / 30;

            byte[] data = ByteBuffer
                .allocate(8)
                .putLong(timeWindow)
                .array();

            Mac mac = Mac.getInstance("HmacSHA1");

            mac.init(
                new SecretKeySpec(key, "HmacSHA1")
            );

            byte[] hash = mac.doFinal(data);

            int offset =
                hash[hash.length - 1] & 0x0F;

            int binary =
                ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);

            int otp = binary % 1_000_000;

            return String.format(
                Locale.ROOT,
                "%06d",
                otp
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                "Unable to generate TOTP",
                exception
            );
        }
    }

    private byte[] decodeBase32(String secret) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                "TOTP secret is required"
            );
        }

        String normalized = secret
            .replace(" ", "")
            .replace("=", "")
            .toUpperCase(Locale.ROOT);

        ByteArrayOutputStream output =
            new ByteArrayOutputStream();

        int buffer = 0;
        int bitsLeft = 0;

        for (char character : normalized.toCharArray()) {

            int value = BASE32.indexOf(character);

            if (value < 0) {

                throw new IllegalArgumentException(
                    "Invalid Base32 secret"
                );
            }

            buffer = (buffer << 5) | value;

            bitsLeft += 5;

            if (bitsLeft >= 8) {

                output.write(
                    (buffer >> (bitsLeft - 8)) & 0xFF
                );

                bitsLeft -= 8;
            }
        }

        return output.toByteArray();
    }
}