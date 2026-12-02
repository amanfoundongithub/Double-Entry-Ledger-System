package com.ledger_core.ledger_core.v2.idempotency.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * Persistence model for a tenant-scoped v2 idempotency lock and cached response.
 *
 * @param id The persisted record identifier.
 * @param version The optimistic-locking version.
 * @param tenantId The owning tenant.
 * @param idempotencyKey The client-provided idempotency key.
 * @param requestHash The hash of the request payload.
 * @param status The request processing state.
 * @param responseStatusCode The cached HTTP status, when completed.
 * @param responsePayload The cached response body, when completed.
 * @param lockedAt The time processing began.
 * @param createdAt The record creation timestamp.
 * @param updatedAt The last update timestamp.
 * @author amanfoundongithub
 * @version 2.1.4
 */
@Document(collection = "idempotency_records_v2")
@CompoundIndexes({
        // Scoped uniqueness per tenant
        @CompoundIndex(name = "idx_tenant_idempotency_key", def = "{'tenantId': 1, 'idempotencyKey': 1}", unique = true)
})
public record IdempotencyRecord(
        @Id String id,
        @Version Long version,
        String tenantId,
        String idempotencyKey,
        String requestHash,
        IdempotencyStatus status,
        Integer responseStatusCode,
        String responsePayload,
        Instant lockedAt,
        @Indexed(expireAfter = "86400s") Instant createdAt,
        Instant updatedAt
) {
    /**
     * Validates the tenant key, request hash, status, and creation timestamp.
     */
    public IdempotencyRecord {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey is required");
        Objects.requireNonNull(requestHash, "requestHash is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    /**
     * Creates a pending record for a request that has acquired its key.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     * @param requestHash The request payload hash.
     * @param now The lock and creation timestamp.
     * @return The pending idempotency record.
     */
    public static IdempotencyRecord start(
            String tenantId,
            String idempotencyKey,
            String requestHash,
            Instant now
    ) {
        return new IdempotencyRecord(
                null,
                null,
                tenantId.trim(),
                idempotencyKey.trim(),
                requestHash,
                IdempotencyStatus.PENDING,
                null,
                null,
                now,
                now,
                now
        );
    }

    /**
     * Creates a completed copy with the response to replay on duplicate requests.
     *
     * @param statusCode The HTTP response status.
     * @param payload The serialized response body.
     * @param now The completion timestamp.
     * @return The completed idempotency record.
     */
    public IdempotencyRecord complete(int statusCode, String payload, Instant now) {
        return new IdempotencyRecord(
                this.id,
                this.version,
                this.tenantId,
                this.idempotencyKey,
                this.requestHash,
                IdempotencyStatus.COMPLETED,
                statusCode,
                payload,
                null,
                this.createdAt,
                now
        );
    }
}