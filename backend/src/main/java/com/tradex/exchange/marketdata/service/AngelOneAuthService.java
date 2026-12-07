package com.tradex.exchange.marketdata.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.marketdata.config.AngelOneConfig;
import com.tradex.exchange.marketdata.dto.AngelOneSession;
import com.tradex.exchange.marketdata.util.AngelOneTokenUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AngelOneAuthService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AngelOneConfig config;

    private final TotpService totpService;

    private final RestClient restClient =
        RestClient.create();


    // ==========================================
    // SESSION CONFIGURATION
    // ==========================================

    private static final Duration RENEWAL_BUFFER =
        Duration.ofMinutes(2);

    private static final Duration AUTH_FAILURE_COOLDOWN =
        Duration.ofSeconds(30);


    // ==========================================
    // SESSION STATE
    // ==========================================

    private AngelOneSession currentSession;

    private Instant nextLoginAllowedAt =
        Instant.EPOCH;


    // ==========================================
    // GET ACTIVE SESSION
    // ==========================================

    public synchronized AngelOneSession getSession() {

        if (
            currentSession != null
            && !currentSession.expiresWithin(RENEWAL_BUFFER)
        ) {

            return currentSession;
        }

        // During cooldown, continue using the existing
        // session only if it has not actually expired.

        if (isAuthenticationCoolingDown()) {

            if (
                currentSession != null
                && !currentSession.isExpired()
            ) {

                return currentSession;
            }

            throw authenticationUnavailable();
        }

        if (currentSession != null) {

            log.info(
                "Angel One session renewal required: "
                + "remainingLifetimeSeconds={}",

                currentSession.remainingLifetimeSeconds()
            );
        }

        try {

            return login();

        } catch (ResponseStatusException exception) {

            // Preserve the previous session if proactive
            // renewal failed before its actual expiration.

            if (
                currentSession != null
                && !currentSession.isExpired()
            ) {

                log.warn(
                    "Angel One session renewal failed. "
                    + "Retaining existing unexpired session."
                );

                return currentSession;
            }

            throw exception;
        }
    }


    // ==========================================
    // AUTHENTICATE WITH ANGEL ONE
    // ==========================================

    public synchronized AngelOneSession login() {

        // Reuse an already healthy session.

        if (
            currentSession != null
            && !currentSession.expiresWithin(RENEWAL_BUFFER)
        ) {

            return currentSession;
        }

        if (isAuthenticationCoolingDown()) {

            throw authenticationUnavailable();
        }

        validateConfiguration();

        log.info(
            "Authenticating Angel One provider session"
        );

        try {

            AngelOneSession newSession =
                authenticateWithProvider();

            // Replace the previous session only after
            // successful authentication and validation.

            currentSession = newSession;

            nextLoginAllowedAt = Instant.EPOCH;

            log.info(
                "Angel One authentication successful: "
                + "authenticatedAt={}, expiresAt={}, "
                + "remainingLifetimeSeconds={}",

                newSession.authenticatedAt(),

                newSession.expiresAt(),

                newSession.remainingLifetimeSeconds()
            );

            return currentSession;

        } catch (RestClientResponseException exception) {

            activateAuthenticationCooldown();

            log.warn(
                "Angel One authentication HTTP failure: "
                + "httpStatus={}",

                exception.getStatusCode().value()
            );

            throw authenticationUnavailable();

        } catch (RestClientException exception) {

            activateAuthenticationCooldown();

            log.warn(
                "Angel One authentication communication failure: "
                + "exceptionType={}",

                exception.getClass().getSimpleName()
            );

            throw authenticationUnavailable();

        } catch (RuntimeException exception) {

            activateAuthenticationCooldown();

            log.warn(
                "Angel One authentication failed: "
                + "exceptionType={}",

                exception.getClass().getSimpleName()
            );

            throw authenticationUnavailable();
        }
    }


    // ==========================================
    // PROVIDER AUTHENTICATION REQUEST
    // ==========================================

    private AngelOneSession authenticateWithProvider() {

        String totp =
            totpService.generateTotp(
                config.getTotpSecret()
            );

        Map<String, String> requestBody = Map.of(

            "clientcode", config.getClientCode(),

            "password", config.getPin(),

            "totp", totp
        );

        Map<?, ?> response = restClient.post()

            .uri(
                config.getBaseUrl()
                + "/rest/auth/angelbroking/user/v1/loginByPassword"
            )

            .header(
                "Content-Type",
                "application/json"
            )

            .header(
                "Accept",
                "application/json"
            )

            .header(
                "X-UserType",
                "USER"
            )

            .header(
                "X-SourceID",
                "WEB"
            )

            .header(
                "X-PrivateKey",
                config.getApiKey()
            )

            .header(
                "X-ClientLocalIP",
                config.getLocalIp()
            )

            .header(
                "X-ClientPublicIP",
                config.getPublicIp()
            )

            .header(
                "X-MACAddress",
                config.getMacAddress()
            )

            .body(requestBody)

            .retrieve()

            .body(Map.class);


        // ======================================
        // VALIDATE AUTHENTICATION RESPONSE
        // ======================================

        if (
            response == null
            || !Boolean.TRUE.equals(response.get("status"))
        ) {

            throw new IllegalStateException(
                "Angel One authentication rejected"
            );
        }

        if (
            !(response.get("data") instanceof Map<?, ?> data)
        ) {

            throw new IllegalStateException(
                "Invalid Angel One authentication response"
            );
        }


        // ======================================
        // EXTRACT SESSION TOKENS
        // ======================================

        String jwtToken =
            requireToken(data, "jwtToken");

        String refreshToken =
            requireToken(data, "refreshToken");

        String feedToken =
            requireToken(data, "feedToken");


        // ======================================
        // EXTRACT JWT EXPIRATION
        // ======================================

        Instant authenticatedAt =
            Instant.now();

        Instant expiresAt =
            AngelOneTokenUtils.extractExpiration(
                jwtToken
            );

        if (
            !expiresAt.isAfter(
                authenticatedAt.plus(RENEWAL_BUFFER)
            )
        ) {

            throw new IllegalStateException(
                "Provider returned an expired or nearly expired JWT"
            );
        }


        // ======================================
        // CREATE VALIDATED SESSION
        // ======================================

        return new AngelOneSession(

            jwtToken,

            refreshToken,

            feedToken,

            authenticatedAt,

            expiresAt
        );
    }


    // ==========================================
    // INVALIDATE CURRENT SESSION
    // ==========================================

    public synchronized void invalidateSession() {

        currentSession = null;

        log.info(
            "Angel One provider session invalidated"
        );
    }


    // ==========================================
    // SESSION STATUS
    // ==========================================

    public synchronized boolean hasValidSession() {

        return currentSession != null
            && !currentSession.isExpired();
    }


    public synchronized Instant getSessionExpiration() {

        return currentSession == null

            ? null

            : currentSession.expiresAt();
    }


    public synchronized long getRemainingLifetimeSeconds() {

        return currentSession == null

            ? 0

            : currentSession.remainingLifetimeSeconds();
    }


    // ==========================================
    // AUTHENTICATION COOLDOWN
    // ==========================================

    public synchronized boolean isAuthenticationCoolingDown() {

        return Instant.now()
            .isBefore(nextLoginAllowedAt);
    }


    private void activateAuthenticationCooldown() {

        nextLoginAllowedAt = Instant.now()
            .plus(AUTH_FAILURE_COOLDOWN);

        log.warn(
            "Angel One authentication cooldown activated: "
            + "durationSeconds={}, nextLoginAllowedAt={}",

            AUTH_FAILURE_COOLDOWN.toSeconds(),

            nextLoginAllowedAt
        );
    }


    private ResponseStatusException authenticationUnavailable() {

        return new ResponseStatusException(

            HttpStatus.SERVICE_UNAVAILABLE,

            "Angel One authentication is temporarily unavailable"
        );
    }


    // ==========================================
    // REQUIRED TOKEN VALIDATION
    // ==========================================

    private String requireToken(
        Map<?, ?> data,
        String key
    ) {

        Object value = data.get(key);

        if (
            !(value instanceof String token)
            || token.isBlank()
        ) {

            throw new IllegalStateException(
                "Missing Angel One session token: " + key
            );
        }

        return token;
    }


    // ==========================================
    // CONFIGURATION VALIDATION
    // ==========================================

    private void validateConfiguration() {

        if (
            config.getApiKey().isBlank()

            || config.getClientCode().isBlank()

            || config.getPin().isBlank()

            || config.getTotpSecret().isBlank()

            || config.getLocalIp().isBlank()

            || config.getPublicIp().isBlank()

            || config.getMacAddress().isBlank()
        ) {

            throw new IllegalStateException(
                "Angel One configuration is incomplete"
            );
        }
    }
}