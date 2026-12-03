package com.ledger_core.ledger_core.v2.idempotency.application;

import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.idempotency.domain.IdempotencyRecord;
import com.ledger_core.ledger_core.v2.idempotency.domain.IdempotencyStatus;
import com.ledger_core.ledger_core.v2.idempotency.infrastructure.IdempotencyRepositoryV2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;

/**
 * Acquires tenant-scoped idempotency locks and stores replayable responses for
 * v2 requests.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
@Service("idempotencyServiceV2")
public class IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);
    private static final Duration LOCK_TIMEOUT = Duration.ofSeconds(60);

    private final IdempotencyRepositoryV2 repository;
    private final Clock clock;

    /**
     * Creates the service with its v2 repository and clock.
     *
     * @param repository The v2 idempotency repository.
     * @param clock The clock used for lock and completion timestamps.
     */
    public IdempotencyService(IdempotencyRepositoryV2 repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Hashes a serialized request payload with SHA-256.
     *
     * @param rawJson The serialized request.
     * @return The lowercase hexadecimal request hash.
     */
    public String hashPayload(String rawJson) {
        Objects.requireNonNull(rawJson, "rawJson is required");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawJson.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Acquires the tenant-scoped key or returns the completed record for replay.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     * @param requestHash The hash of the serialized request.
     * @return Empty when the caller acquires the key, or the completed response
     *         record when it can be replayed.
     * @throws DomainException If the key is invalid, reused with another payload,
     *         or currently locked by another request.
     */
    public Optional<IdempotencyRecord> tryAcquire(String tenantId, String idempotencyKey, String requestHash) {
        validateKey(idempotencyKey);
        validateTenant(tenantId);

        String normalizedTenantId = tenantId.trim();
        String normalizedKey = idempotencyKey.trim();
        Instant now = Instant.now(clock);

        // 1. Check if record already exists
        Optional<IdempotencyRecord> existingOpt =
                repository.findByTenantIdAndIdempotencyKey(normalizedTenantId, normalizedKey);

        if (existingOpt.isPresent()) {
            IdempotencyRecord existing = existingOpt.get();

            // Mismatch Check: Same key, different body
            if (!existing.requestHash().equals(requestHash)) {
                throw new DomainException(String.format(
                        "Idempotency-Key '%s' was already used with a different request payload", normalizedKey
                ));
            }

            // Cached Response: Return directly
            if (existing.status() == IdempotencyStatus.COMPLETED) {
                return Optional.of(existing);
            }

            // In-Flight Check: Stale lock recovery
            if (existing.status() == IdempotencyStatus.PENDING) {
                boolean isLockStale = existing.lockedAt() != null
                        && Duration.between(existing.lockedAt(), now).compareTo(LOCK_TIMEOUT) > 0;

                if (!isLockStale) {
                    throw new ConcurrentRequestException(String.format(
                            "A request with Idempotency-Key '%s' is currently in progress. Please retry shortly.", normalizedKey
                    ));
                }

                log.warn("Stale lock detected for key: {} in tenant: {}. Overriding lock.", normalizedKey, normalizedTenantId);
                repository.deleteByTenantIdAndIdempotencyKey(normalizedTenantId, normalizedKey);
            }
        }

        // 2. Atomically insert PENDING lock
        try {
            IdempotencyRecord pendingRecord =
                    IdempotencyRecord.start(normalizedTenantId, normalizedKey, requestHash, now);
            repository.save(pendingRecord);
            return Optional.empty(); // Lock acquired, proceed to execute
        } catch (DuplicateKeyException e) {
            // Race condition caught: another concurrent thread beat us to the insert
            throw new ConcurrentRequestException(String.format(
                    "Concurrent request detected for Idempotency-Key '%s'. Please retry shortly.", normalizedKey
            ));
        }
    }

    /**
     * Marks the acquired request as completed and caches its response.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     * @param statusCode The HTTP response status.
     * @param responsePayload The serialized response body.
     * @throws DomainException If the key is invalid or no acquired record exists.
     */
    public void complete(String tenantId, String idempotencyKey, int statusCode, String responsePayload) {
        validateKey(idempotencyKey);
        validateTenant(tenantId);

        String normalizedTenantId = tenantId.trim();
        String normalizedKey = idempotencyKey.trim();
        Instant now = Instant.now(clock);
        repository.findByTenantIdAndIdempotencyKey(normalizedTenantId, normalizedKey)
                .map(record -> record.complete(statusCode, responsePayload, now))
                .map(repository::save)
                .orElseThrow(() -> new DomainException(
                        "No acquired idempotency record found for key: " + normalizedKey
                ));
    }

    /**
     * Releases an acquired lock when request processing fails.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     */
    public void releaseLockOnFailure(String tenantId, String idempotencyKey) {
        if (tenantId != null && !tenantId.isBlank() && idempotencyKey != null && !idempotencyKey.isBlank()) {
            try {
                repository.deleteByTenantIdAndIdempotencyKey(tenantId.trim(), idempotencyKey.trim());
            } catch (Exception e) {
                log.error("Failed to release idempotency lock for key: {}", idempotencyKey, e);
            }
        }
    }

    private void validateKey(String key) {
        if (key == null || key.isBlank()) {
            throw new DomainException("Idempotency-Key header is required");
        }
    }

    private void validateTenant(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            throw new DomainException("tenantId is required");
        }
    }

    public static class ConcurrentRequestException extends DomainException {
        /**
         * Creates an exception for a request whose idempotency key is in use.
         *
         * @param message The conflict detail.
         */
        public ConcurrentRequestException(String message) {
            super(message);
        }
    }
}