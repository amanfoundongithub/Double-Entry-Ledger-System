package com.ledger_core.ledger_core.accounts.api.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.CashFlowCategory;

import java.util.Map;

public record UpdateAccountCommand(
        String tenantId,
        String accountId,
        String name,
        String description,
        CashFlowCategory cashFlowCategory,
        boolean cashEquivalent,
        boolean allowDirectPosting,
        Map<String, String> metadata,
        String actor,
        String auditReason
) {}