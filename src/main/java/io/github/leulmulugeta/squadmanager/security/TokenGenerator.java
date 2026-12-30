package io.github.leulmulugeta.squadmanager.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class TokenGenerator {

    private final SecretKey key;
    private final Duration jwtExpiration;

    public TokenGenerator(@Value("${app.jwt.secret}") String jwtSecret,
                          @Value("${app.jwt.expiration}") Duration jwtExpiration) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        this.jwtExpiration = jwtExpiration;
    }

    public String generateJwtToken(String username) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(jwtExpiration);

        return Jwts.builder()
                .subject(username)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }
}
