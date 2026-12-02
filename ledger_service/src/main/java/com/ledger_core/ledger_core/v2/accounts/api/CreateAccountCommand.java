package com.ledger_core.ledger_core.v2.accounts.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import java.util.Map;

/**
 * Application command containing the data required to create an account.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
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
) {
}