package com.tradex.exchange.marketdata.util;

import java.time.Instant;
import java.util.Base64;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class AngelOneTokenUtils {

    private static final ObjectMapper OBJECT_MAPPER =
        new ObjectMapper();

    private AngelOneTokenUtils() {
    }


    // ==========================================
    // EXTRACT JWT EXPIRATION
    // ==========================================

    public static Instant extractExpiration(
        String jwtToken
    ) {

        if (jwtToken == null || jwtToken.isBlank()) {

            throw new IllegalArgumentException(
                "Provider JWT is missing"
            );
        }

        try {

            String[] parts = jwtToken.split("\\.", -1);

            if (parts.length != 3) {

                throw new IllegalArgumentException(
                    "Invalid JWT structure"
                );
            }

            byte[] decodedPayload =
                Base64.getUrlDecoder()
                    .decode(parts[1]);

            JsonNode payload =
                OBJECT_MAPPER.readTree(decodedPayload);

            JsonNode expiration =
                payload.get("exp");

            if (
                expiration == null
                || !expiration.isIntegralNumber()
            ) {

                throw new IllegalArgumentException(
                    "JWT expiration claim is missing"
                );
            }

            return Instant.ofEpochSecond(
                expiration.asLong()
            );

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                "Unable to extract provider JWT expiration"
            );
        }
    }
}