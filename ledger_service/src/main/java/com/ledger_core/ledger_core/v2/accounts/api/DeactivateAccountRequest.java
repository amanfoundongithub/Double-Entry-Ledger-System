package com.ledger_core.ledger_core.v2.accounts.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * API request containing the reason for deactivating an account.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public record DeactivateAccountRequest(
        @NotBlank(message = "Audit reason is required when deactivating an account")
        @Size(max = 255, message = "Reason cannot exceed 255 characters")
        String reason
) {
}