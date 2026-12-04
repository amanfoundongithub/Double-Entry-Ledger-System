package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private JwtService service(String secret, Instant now) {
        SecurityProperties properties = new SecurityProperties(secret, Duration.ofHours(1), null, null, null);
        return new JwtService(properties, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void verifiesAnIssuedToken() {
        JwtService jwt = service(SECRET, NOW);
        var claims = jwt.verify(jwt.issue("user-1", "acme", 3).value());
        assertEquals("user-1", claims.userId());
        assertEquals("acme", claims.tenantId());
        assertEquals(3, claims.tokenVersion());
        assertEquals(NOW.plus(Duration.ofHours(1)), claims.expiresAt());
    }

    @Test
    void rejectsExpiredToken() {
        String token = service(SECRET, NOW).issue("user-1", "acme", 0).value();
        JwtService later = service(SECRET, NOW.plus(Duration.ofHours(2)));
        assertEquals(401, assertThrows(ApiException.class, () -> later.verify(token)).status().value());
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = service("another-secret-another-secret-another-1", NOW).issue("user-1", "acme", 0).value();
        assertThrows(ApiException.class, () -> service(SECRET, NOW).verify(token));
    }

    @Test
    void rejectsTamperedAndMalformedTokens() {
        JwtService jwt = service(SECRET, NOW);
        String token = jwt.issue("user-1", "acme", 0).value();
        String[] parts = token.split("\\.");
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin\",\"tid\":\"platform\",\"ver\":0,\"iss\":\"ledger-core\",\"exp\":4102444800}".getBytes());
        assertThrows(ApiException.class, () -> jwt.verify(parts[0] + "." + forgedPayload + "." + parts[2]));
        assertThrows(ApiException.class, () -> jwt.verify("not-a-jwt"));
    }

    @Test
    void rejectsShortConfiguredSecret() {
        assertThrows(IllegalStateException.class, () -> service("too-short", NOW));
    }
}
