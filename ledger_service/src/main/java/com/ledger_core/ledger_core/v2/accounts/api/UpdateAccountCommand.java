package com.ledger_core.ledger_core.v2.accounts.api;

import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;

import java.util.Map;

/**
 * Application command containing the data required to update an account.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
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
) {
}