package com.tradex.exchange.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expiration;

    public JwtService(
        @Value("${tradex.jwt.secret}") String secret,
        @Value("${tradex.jwt.expiration}") long expiration
    ) {
        this.signingKey = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(secret)
        );

        this.expiration = expiration;
    }

    // Generate JWT
    public String generateToken(UserDetails userDetails) {

        Date now = new Date();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuedAt(now)
                .expiration(
                    new Date(now.getTime() + expiration)
                )
                .signWith(signingKey)
                .compact();
    }

    // Extract username
    public String extractUsername(String token) {

        return extractClaims(token).getSubject();
    }

    // Validate token
    public boolean isTokenValid(
        String token,
        UserDetails userDetails
    ) {

        Claims claims = extractClaims(token);

        return claims.getSubject()
                .equals(userDetails.getUsername())

                && claims.getExpiration()
                .after(new Date())

                && userDetails.isEnabled()

                && userDetails.isAccountNonLocked();
    }

    // Extract JWT claims
    private Claims extractClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpiration() {

        return expiration;
    }
}