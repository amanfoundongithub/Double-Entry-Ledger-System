package com.ledger_core.ledger_core.v2.idempotency.domain;

/**
 * Processing states for a v2 idempotent request.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
public enum IdempotencyStatus {
    /**
     * Request is currently being processed by another thread/worker.
     */
    PENDING,

    /**
     * Request completed successfully. Cached response is immutable and replayable.
     */
    COMPLETED,

    /**
     * Processing failed with an unrecoverable internal error. Allows retry with new payload.
     */
    FAILED
}