package com.ledger_core.ledger_core.v2.users.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to update a user's profile.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record UpdateUserRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 120, message = "Display name must not exceed 120 characters")
        String displayName
) {
}
