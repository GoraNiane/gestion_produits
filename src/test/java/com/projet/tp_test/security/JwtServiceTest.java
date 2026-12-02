package com.projet.tp_test.security;

import com.projet.tp_test.entity.Role;
import com.projet.tp_test.entity.User;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static String randomSecretBase64() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void constructor_rejectsMissingShortOrInvalidBase64Secrets() {
        assertThatThrownBy(() -> new JwtService(null, 900, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("   ", 900, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("not-valid-base64!!!", 900, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);

        String tooShort = Base64.getEncoder().encodeToString("short-secret".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new JwtService(tooShort, 900, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);

        String valid = randomSecretBase64();
        assertThatThrownBy(() -> new JwtService(valid, 0, Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void generateAndVerifyToken_extractsUserIdAndDoesNotLeakPassword() {
        String secret = randomSecretBase64();
        Instant fixedNow = Instant.parse("2026-12-01T12:00:00Z");
        JwtService jwtService = new JwtService(secret, 900, Clock.fixed(fixedNow, ZoneOffset.UTC));

        User user = new User("Alice", "alice@example.com", "$2a$10$secretHashValue", Role.USER);
        user.setId(42L);

        String token = jwtService.generateToken(user);
        assertThat(token).doesNotContain("secretHashValue");

        Optional<Long> extractedId = jwtService.extractUserId(token);
        assertThat(extractedId).contains(42L);
    }

    @Test
    void extractUserId_rejectsTamperedUnsignedMalformedAndExpiredTokens() {
        String secret = randomSecretBase64();
        Instant issueTime = Instant.parse("2026-12-01T12:00:00Z");
        JwtService issuer = new JwtService(secret, 60, Clock.fixed(issueTime, ZoneOffset.UTC));

        User user = new User("Alice", "alice@example.com", "hash", Role.ADMIN);
        user.setId(7L);
        String validToken = issuer.generateToken(user);

        // Jeton altéré
        String[] parts = validToken.split("\\.");
        String tamperedSig = parts[2].substring(0, parts[2].length() - 2) + "aa";
        String tamperedToken = parts[0] + "." + parts[1] + "." + tamperedSig;
        assertThat(issuer.extractUserId(tamperedToken)).isEmpty();

        // Jeton non signé (alg=none)
        String headerNone = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String unsignedToken = headerNone + "." + parts[1] + ".";
        assertThat(issuer.extractUserId(unsignedToken)).isEmpty();

        // Jeton mal formé / vide
        assertThat(issuer.extractUserId("not.a.jwt")).isEmpty();
        assertThat(issuer.extractUserId("")).isEmpty();
        assertThat(issuer.extractUserId(null)).isEmpty();

        // Jeton expiré (horloge avancée au-delà de TTL + tolérance)
        JwtService expiredVerifier = new JwtService(
                secret,
                60,
                Clock.fixed(issueTime.plusSeconds(120), ZoneOffset.UTC)
        );
        assertThat(expiredVerifier.extractUserId(validToken)).isEmpty();
    }
}
