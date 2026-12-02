package com.projet.tp_test.security;

import com.projet.tp_test.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String EXPECTED_ALGORITHM = "HS256";

    private final SecretKey secretKey;
    private final long ttlSeconds;
    private final Clock clock;

    @Autowired
    public JwtService(
            @Value("${app.jwt.secret-base64}") String secretBase64,
            @Value("${app.jwt.ttl-seconds:900}") long ttlSeconds
    ) {
        this(secretBase64, ttlSeconds, Clock.systemUTC());
    }

    public JwtService(String secretBase64, long ttlSeconds, Clock clock) {
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException("La variable JWT_SECRET_BASE64 est obligatoire");
        }
        byte[] decodedKey;
        try {
            decodedKey = Base64.getDecoder().decode(secretBase64.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("La variable JWT_SECRET_BASE64 n'est pas un encodage Base64 valide");
        }
        if (decodedKey.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("La clé JWT décodée doit contenir au moins 32 octets aléatoires");
        }
        if (ttlSeconds <= 0) {
            throw new IllegalStateException("La durée de vie JWT (JWT_TTL_SECONDS) doit être strictement positive");
        }
        this.secretKey = new SecretKeySpec(decodedKey, "HmacSHA256");
        this.ttlSeconds = ttlSeconds;
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    public String generateToken(User user) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Impossible de générer un JWT pour un utilisateur sans identifiant");
        }
        Instant now = clock.instant();
        Instant expiration = now.plusSeconds(ttlSeconds);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<Long> extractUserId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Jws<Claims> jws = Jwts.parser()
                    .verifyWith(secretKey)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token);

            if (!EXPECTED_ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
                return Optional.empty();
            }

            Claims claims = jws.getPayload();
            if (claims.getExpiration() == null || claims.getSubject() == null || claims.getSubject().isBlank()) {
                return Optional.empty();
            }

            return Optional.of(Long.parseLong(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}
