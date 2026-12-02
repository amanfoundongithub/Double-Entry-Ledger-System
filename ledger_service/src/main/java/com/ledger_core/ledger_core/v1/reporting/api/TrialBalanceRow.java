package com.ledger_core.ledger_core.v1.reporting.api;

import java.math.BigDecimal;

import com.ledger_core.ledger_core.v1.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v1.accounts.domain.NormalSide;

public record TrialBalanceRow(
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        NormalSide normalSide,
        boolean contra,
        BigDecimal totalDebits,
        BigDecimal totalCredits,
        BigDecimal netBalance
) {
}