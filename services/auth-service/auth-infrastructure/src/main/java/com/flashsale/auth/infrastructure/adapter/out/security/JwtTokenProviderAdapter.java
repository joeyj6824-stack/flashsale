package com.flashsale.auth.infrastructure.adapter.out.security;

import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.application.port.out.TokenProviderPort;
import com.flashsale.auth.domain.model.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtTokenProviderAdapter implements TokenProviderPort {

    private static final String CLAIM_TYPE = "typ";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey secretKey;
    private final long accessExpirationSeconds;
    private final long refreshExpirationSeconds;

    public JwtTokenProviderAdapter(
            @Value("${auth.jwt.secret}") String secret,
            @Value("${auth.jwt.access-expiration-seconds:3600}") long accessExpirationSeconds,
            @Value("${auth.jwt.refresh-expiration-seconds:604800}") long refreshExpirationSeconds) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpirationSeconds = accessExpirationSeconds;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    @Override
    public TokenPair generateTokenPair(UserId userId) {
        return new TokenPair(
                generateToken(userId, TYPE_ACCESS, accessExpirationSeconds),
                generateToken(userId, TYPE_REFRESH, refreshExpirationSeconds));
    }

    @Override
    public UserId parseAccessToken(String token) {
        return parseToken(token, TYPE_ACCESS);
    }

    @Override
    public UserId parseRefreshToken(String token) {
        return parseToken(token, TYPE_REFRESH);
    }

    private UserId parseToken(String token, String expectedType) {
        Claims claims = parseClaims(token);
        if (!expectedType.equals(claims.get(CLAIM_TYPE, String.class))) {
            throw new IllegalArgumentException("invalid token type");
        }
        return UserId.of(claims.getSubject());
    }

    private String generateToken(UserId userId, String type, long expirationSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_TYPE, type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationSeconds)))
                .signWith(secretKey)
                .compact();
    }

    private Claims parseClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException exception) {
            throw new IllegalArgumentException("token expired", exception);
        }
    }
}
