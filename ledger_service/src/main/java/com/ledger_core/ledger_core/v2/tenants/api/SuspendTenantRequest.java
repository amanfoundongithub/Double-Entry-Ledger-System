package com.ledger_core.ledger_core.v2.tenants.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to suspend an organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record SuspendTenantRequest(
        @NotBlank(message = "A reason is required")
        @Size(max = 255, message = "Reason must not exceed 255 characters")
        String reason
) {
}
