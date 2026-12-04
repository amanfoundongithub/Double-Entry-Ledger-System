package com.ledger_core.ledger_core.v2.auth.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Credentials for signing in to an organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record LoginRequest(
        @NotBlank(message = "Organization is required")
        String tenantId,

        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Password is required")
        String password
) {
}
