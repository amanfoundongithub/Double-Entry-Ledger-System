package com.ledger_core.ledger_core.v2.idempotency.infrastructure;

import com.ledger_core.ledger_core.v2.idempotency.domain.IdempotencyRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

/**
 * Tenant-scoped persistence operations for v2 idempotency records.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
public interface IdempotencyRepositoryV2 extends MongoRepository<IdempotencyRecord, String> {

    /**
     * Finds an idempotency record by its tenant and client-provided key.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     * @return The matching record, if present.
     */
    Optional<IdempotencyRecord> findByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);

    /**
     * Deletes an idempotency record by its tenant and client-provided key.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The client-provided key.
     */
    void deleteByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);
}