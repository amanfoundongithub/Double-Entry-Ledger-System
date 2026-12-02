package com.ledger_core.ledger_core.accounts.api.v2;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeactivateAccountRequest(
        @NotBlank(message = "Audit reason is required when deactivating an account")
        @Size(max = 255, message = "Reason cannot exceed 255 characters")
        String reason
) {}