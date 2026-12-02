package com.ledger_core.ledger_core.accounts.api.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.AccountType;
import com.ledger_core.ledger_core.accounts.domain.v2.CashFlowCategory;
import com.ledger_core.ledger_core.accounts.domain.v2.NormalSide;

import java.util.Map;

public record CreateAccountCommand(
        String tenantId,
        String code,
        String name,
        AccountType type,
        NormalSide normalSide,
        CashFlowCategory cashFlowCategory,
        boolean cashEquivalent,
        boolean contra,
        String currency,
        String description,
        String parentId,
        boolean allowDirectPosting,
        boolean systemAccount,
        Map<String, String> metadata,
        String actor,
        String auditReason
) {}