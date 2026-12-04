package com.ledger_core.ledger_core.v2.users.api;

import com.ledger_core.ledger_core.v2.security.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Request to create a user. When no password is supplied a temporary one is
 * generated and returned once.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record CreateUserRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "A valid email address is required")
        @Size(max = 254, message = "Email must not exceed 254 characters")
        String email,

        @NotBlank(message = "Display name is required")
        @Size(max = 120, message = "Display name must not exceed 120 characters")
        String displayName,

        @NotEmpty(message = "At least one role is required")
        Set<Role> roles,

        @Size(max = 128, message = "Password must not exceed 128 characters")
        String password
) {
}
