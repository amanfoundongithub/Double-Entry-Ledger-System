package com.ledger_core.ledger_core.v2.tenants.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request to create an organization together with its first administrator.
 * When the administrator password is omitted, a temporary one is generated.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record CreateTenantRequest(
        @NotBlank(message = "Organization ID is required")
        @Pattern(
                regexp = "^[a-z0-9][a-z0-9-]{1,38}[a-z0-9]$",
                message = "ID must be 3-40 characters: lowercase letters, digits or hyphens")
        String id,

        @NotBlank(message = "Organization name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String name,

        @Size(max = 200, message = "Legal name must not exceed 200 characters")
        String legalName,

        @Email(message = "Contact email must be valid")
        @Size(max = 254, message = "Contact email must not exceed 254 characters")
        String contactEmail,

        @NotNull(message = "Administrator details are required")
        @Valid
        Admin admin
) {

    /**
     * The first administrator of the organization.
     *
     * @param email       The login email.
     * @param displayName The display name.
     * @param password    An optional initial password.
     */
    public record Admin(
            @NotBlank(message = "Administrator email is required")
            @Email(message = "A valid administrator email is required")
            String email,

            @NotBlank(message = "Administrator name is required")
            @Size(max = 120, message = "Administrator name must not exceed 120 characters")
            String displayName,

            @Size(max = 128, message = "Password must not exceed 128 characters")
            String password
    ) {
    }
}
