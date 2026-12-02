package com.ledger_core.ledger_core.v2.accounts.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * Validated API request for creating an account.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public record CreateAccountRequest(
        @NotBlank(message = "Account code is required")
        @Pattern(
                regexp = "^[A-Z0-9._\\-]{1,32}$",
                message = "Code must be 1-32 alphanumeric characters, '.', '_', or '-'"
        )
        String code,

        @NotBlank(message = "Account name is required")
        @Size(max = 120, message = "Account name must not exceed 120 characters")
        String name,

        @NotNull(message = "Account type is required")
        AccountType type,

        NormalSide normalSide,

        CashFlowCategory cashFlowCategory,

        boolean cashEquivalent,

        boolean contra,

        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a valid 3-letter ISO-4217 code")
        String currency,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        String parentId,

        boolean allowDirectPosting,

        boolean systemAccount,

        Map<String, String> metadata,

        @NotBlank(message = "Audit reason is required for account creation")
        @Size(max = 255, message = "Audit reason cannot exceed 255 characters")
        String reason
) {
    /**
     * Converts this request into the application command.
     *
     * @param tenantId The owning tenant.
     * @param actor The actor creating the account.
     * @return The account creation command.
     */
    public CreateAccountCommand toCommand(String tenantId, String actor) {
        return new CreateAccountCommand(
                tenantId,
                code,
                name,
                type,
                normalSide,
                cashFlowCategory,
                cashEquivalent,
                contra,
                currency,
                description,
                parentId,
                allowDirectPosting,
                systemAccount,
                metadata,
                actor,
                reason
        );
    }
}