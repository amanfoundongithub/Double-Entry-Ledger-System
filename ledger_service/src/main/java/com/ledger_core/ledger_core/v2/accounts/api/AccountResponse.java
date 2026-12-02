package com.ledger_core.ledger_core.v2.accounts.api;

import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import java.time.Instant;
import java.util.Map;

/**
 * API representation of an account, including its configuration and audit metadata.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public record AccountResponse(
        String id,
        Long version,
        String tenantId,
        String code,
        String name,
        AccountType type,
        NormalSide normalSide,
        CashFlowCategory cashFlowCategory,
        boolean cashEquivalent,
        boolean contra,
        String currency,
        boolean active,
        String description,
        String parentId,
        boolean allowDirectPosting,
        boolean systemAccount,
        Map<String, String> metadata,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy,
        String lastChangeReason
) {
    /**
     * Creates an API response from an account entity.
     *
     * @param account The account to represent.
     * @return The corresponding account response.
     */
    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getVersion(),
                account.getTenantId(),
                account.getCode(),
                account.getName(),
                account.getType(),
                account.getNormalSide(),
                account.getCashFlowCategory(),
                account.isCashEquivalent(),
                account.isContra(),
                account.getCurrency(),
                account.isActive(),
                account.getDescription(),
                account.getParentId(),
                account.isAllowDirectPosting(),
                account.isSystemAccount(),
                account.getMetadata(),
                account.getCreatedAt(),
                account.getCreatedBy(),
                account.getUpdatedAt(),
                account.getUpdatedBy(),
                account.getLastChangeReason()
        );
    }
}