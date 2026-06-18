package com.flashsale.flashsale.infrastructure.adapter.out.security;

import com.flashsale.flashsale.application.port.out.TokenValidatorPort;
import com.flashsale.domain.model.UserId;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtTokenValidatorAdapter implements TokenValidatorPort {

    private static final String CLAIM_TYPE = "typ";
    private static final String TYPE_ACCESS = "access";

    private final SecretKey secretKey;

    public JwtTokenValidatorAdapter(@Value("${flash-sale.jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public UserId parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class))) {
                throw new IllegalArgumentException("invalid token type");
            }
            return UserId.of(claims.getSubject());
        } catch (ExpiredJwtException exception) {
            throw new IllegalArgumentException("token expired", exception);
        }
    }
}
