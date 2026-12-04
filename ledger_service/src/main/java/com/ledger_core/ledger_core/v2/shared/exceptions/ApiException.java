package com.ledger_core.ledger_core.v2.shared.exceptions;

import org.springframework.http.HttpStatus;

/**
 * An error that maps directly to an HTTP status and a stable machine-readable
 * code, used for authentication, authorization and tenant/user management.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    /**
     * Creates an API exception.
     *
     * @param status The HTTP status to respond with.
     * @param code   A stable code clients can branch on.
     * @param message The human-readable detail.
     */
    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Creates a 401 error for a missing, invalid or expired credential.
     *
     * @param message The detail message.
     * @return The exception.
     */
    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", message);
    }

    /**
     * Creates a 403 error for an authenticated caller lacking access.
     *
     * @param message The detail message.
     * @return The exception.
     */
    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    /**
     * Creates a 404 error.
     *
     * @param message The detail message.
     * @return The exception.
     */
    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", message);
    }

    /**
     * Creates a 409 error.
     *
     * @param message The detail message.
     * @return The exception.
     */
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "CONFLICT", message);
    }

    /**
     * Returns the HTTP status.
     *
     * @return The status.
     */
    public HttpStatus status() {
        return status;
    }

    /**
     * Returns the machine-readable error code.
     *
     * @return The code.
     */
    public String code() {
        return code;
    }
}
