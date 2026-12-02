package com.ledger_core.ledger_core.v1.reporting.api;

import java.math.BigDecimal;

import com.ledger_core.ledger_core.v1.accounts.domain.AccountType;

public record StatementLine(
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        boolean contra,
        BigDecimal amount
) {
}