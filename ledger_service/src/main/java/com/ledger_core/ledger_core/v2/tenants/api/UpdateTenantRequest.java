package com.ledger_core.ledger_core.v2.tenants.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to update an organization profile.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record UpdateTenantRequest(
        @NotBlank(message = "Organization name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String name,

        @Size(max = 200, message = "Legal name must not exceed 200 characters")
        String legalName,

        @Email(message = "Contact email must be valid")
        @Size(max = 254, message = "Contact email must not exceed 254 characters")
        String contactEmail
) {
}
