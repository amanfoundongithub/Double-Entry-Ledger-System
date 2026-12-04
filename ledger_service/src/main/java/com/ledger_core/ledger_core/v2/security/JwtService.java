package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Issues and verifies HS256-signed access tokens.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final String ISSUER = "ledger-core";
    private static final String TENANT_CLAIM = "tid";
    private static final String VERSION_CLAIM = "ver";

    private final byte[] secret;
    private final SecurityProperties properties;
    private final Clock clock;

    /**
     * Creates the service, generating an ephemeral secret when none is configured.
     *
     * @param properties The security settings.
     * @param clock      The clock used for issue and expiry times.
     */
    public JwtService(SecurityProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        String configured = properties.jwtSecret();
        if (configured == null || configured.isBlank()) {
            byte[] random = new byte[48];
            new SecureRandom().nextBytes(random);
            this.secret = random;
            log.warn("ledger-core.security.jwt-secret is not set; using a random secret. "
                    + "Tokens will be invalid after a restart and across instances.");
        } else {
            byte[] bytes = configured.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException("ledger-core.security.jwt-secret must be at least 32 bytes long");
            }
            this.secret = bytes;
        }
    }

    /**
     * The verified contents of an access token.
     *
     * @param userId       The user identifier.
     * @param tenantId     The organization identifier.
     * @param tokenVersion The user's token version at issue time.
     * @param expiresAt    The expiry instant.
     */
    public record TokenClaims(String userId, String tenantId, int tokenVersion, Instant expiresAt) {
    }

    /**
     * An issued token with its expiry.
     *
     * @param value     The serialized token.
     * @param expiresAt The expiry instant.
     */
    public record IssuedToken(String value, Instant expiresAt) {
    }

    /**
     * Issues an access token for a user.
     *
     * @param userId       The user identifier.
     * @param tenantId     The organization identifier.
     * @param tokenVersion The user's current token version.
     * @return The signed token.
     */
    public IssuedToken issue(String userId, String tenantId, int tokenVersion) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.accessTokenTtl());
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(userId)
                .claim(TENANT_CLAIM, tenantId)
                .claim(VERSION_CLAIM, tokenVersion)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiresAt))
                .jwtID(UUID.randomUUID().toString())
                .build();
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return new IssuedToken(jwt.serialize(), expiresAt);
        } catch (JOSEException e) {
            throw new IllegalStateException("Unable to sign access token", e);
        }
    }

    /**
     * Verifies a token's signature, issuer and expiry.
     *
     * @param token The serialized token.
     * @return The verified claims.
     * @throws ApiException With status 401 when the token is malformed, forged or expired.
     */
    public TokenClaims verify(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(secret))) {
                throw ApiException.unauthorized("Invalid access token");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date expiry = claims.getExpirationTime();
            if (!ISSUER.equals(claims.getIssuer()) || expiry == null || !expiry.toInstant().isAfter(clock.instant())) {
                throw ApiException.unauthorized("Access token expired");
            }
            String tenantId = claims.getStringClaim(TENANT_CLAIM);
            Number version = (Number) claims.getClaim(VERSION_CLAIM);
            if (claims.getSubject() == null || tenantId == null || version == null) {
                throw ApiException.unauthorized("Invalid access token");
            }
            return new TokenClaims(claims.getSubject(), tenantId, version.intValue(), expiry.toInstant());
        } catch (ParseException | JOSEException | ClassCastException e) {
            throw ApiException.unauthorized("Invalid access token");
        }
    }
}
