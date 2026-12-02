package com.ledger_core.ledger_core.accounts.api.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountType;
import com.ledger_core.ledger_core.accounts.domain.v2.CashFlowCategory;
import com.ledger_core.ledger_core.accounts.domain.v2.NormalSide;

import java.time.Instant;
import java.util.Map;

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
    public static AccountResponse from(Account a) {
        return new AccountResponse(
                a.getId(),
                a.getVersion(),
                a.getTenantId(),
                a.getCode(),
                a.getName(),
                a.getType(),
                a.getNormalSide(),
                a.getCashFlowCategory(),
                a.isCashEquivalent(),
                a.isContra(),
                a.getCurrency(),
                a.isActive(),
                a.getDescription(),
                a.getParentId(),
                a.isAllowDirectPosting(),
                a.isSystemAccount(),
                a.getMetadata(),
                a.getCreatedAt(),
                a.getCreatedBy(),
                a.getUpdatedAt(),
                a.getUpdatedBy(),
                a.getLastChangeReason()
        );
    }
}