package com.ledger_core.ledger_core.v2.shared.exceptions;

/**
 * Base exception for v2 ledger domain violations.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
public class DomainException extends RuntimeException {

    /**
     * Creates a v2 domain exception with a detail message.
     *
     * @param message The domain violation detail.
     */
    public DomainException(String message) {
        super(message);
    }

    /**
     * Creates a v2 domain exception with a detail message and cause.
     *
     * @param message The domain violation detail.
     * @param cause The underlying cause.
     */
    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
