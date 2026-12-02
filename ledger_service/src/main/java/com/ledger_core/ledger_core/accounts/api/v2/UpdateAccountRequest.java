package com.ledger_core.ledger_core.accounts.api.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.CashFlowCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record UpdateAccountRequest(
        @NotBlank(message = "Account name is required")
        @Size(max = 120, message = "Account name must not exceed 120 characters")
        String name,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        CashFlowCategory cashFlowCategory,

        boolean cashEquivalent,

        boolean allowDirectPosting,

        Map<String, String> metadata,

        @NotBlank(message = "Audit reason is required for account modification")
        @Size(max = 255, message = "Audit reason cannot exceed 255 characters")
        String reason
) {
    public UpdateAccountCommand toCommand(String tenantId, String accountId, String actor) {
        return new UpdateAccountCommand(
                tenantId,
                accountId,
                name,
                description,
                cashFlowCategory,
                cashEquivalent,
                allowDirectPosting,
                metadata,
                actor,
                reason
        );
    }
}