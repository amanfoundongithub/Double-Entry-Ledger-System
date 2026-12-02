package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * An account's opening balance and activity in a trial balance.
 *
 * @param accountId The account identifier.
 * @param accountCode The account code.
 * @param accountName The account display name.
 * @param accountType The account category.
 * @param normalSide The account's normal balance side.
 * @param contra Whether the account is a contra account.
 * @param openingBalance The account's opening balance.
 * @param periodDebits Total debits during the period.
 * @param periodCredits Total credits during the period.
 * @param netDebitBalance The resulting debit balance.
 * @param netCreditBalance The resulting credit balance.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record TrialBalanceRow(
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        NormalSide normalSide,
        boolean contra,
        BigDecimal openingBalance,
        BigDecimal periodDebits,
        BigDecimal periodCredits,
        BigDecimal netDebitBalance,
        BigDecimal netCreditBalance
) {
    /**
     * Validates required account fields and normalizes nullable balances.
     */
    public TrialBalanceRow {
        Objects.requireNonNull(accountId, "accountId is required");
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(accountName, "accountName is required");
        Objects.requireNonNull(accountType, "accountType is required");
        Objects.requireNonNull(normalSide, "normalSide is required");

        openingBalance = openingBalance != null ? openingBalance : BigDecimal.ZERO;
        periodDebits = periodDebits != null ? periodDebits : BigDecimal.ZERO;
        periodCredits = periodCredits != null ? periodCredits : BigDecimal.ZERO;
        netDebitBalance = netDebitBalance != null ? netDebitBalance : BigDecimal.ZERO;
        netCreditBalance = netCreditBalance != null ? netCreditBalance : BigDecimal.ZERO;
    }
}