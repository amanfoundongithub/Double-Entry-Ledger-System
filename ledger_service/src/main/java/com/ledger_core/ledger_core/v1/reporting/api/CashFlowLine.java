package com.ledger_core.ledger_core.v1.reporting.api;

import java.math.BigDecimal;

import com.ledger_core.ledger_core.v1.accounts.domain.CashFlowCategory;

public record CashFlowLine(
        String accountId,
        String accountCode,
        String accountName,
        CashFlowCategory category,
        BigDecimal amount
) {
}