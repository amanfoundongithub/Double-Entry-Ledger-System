package com.ledger_core.ledger_core.v2.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request for a signed-in user to replace their password.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(max = 128, message = "Password must not exceed 128 characters")
        String newPassword
) {
}
