package com.ledger_core.ledger_core.v1.idempotency.infrastructure;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ledger_core.ledger_core.v1.idempotency.domain.IdempotencyRecord;

import java.util.Optional;

public interface IdempotencyRepository extends MongoRepository<IdempotencyRecord, String> {
    Optional<IdempotencyRecord> findByIdempotencyKey(String idempotencyKey);
}