package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Account ledger report with balances and posted entry lines for a date range.
 *
 * @param tenantId The owning tenant.
 * @param accountId The account identifier.
 * @param accountCode The account code.
 * @param accountName The account display name.
 * @param accountType The account category.
 * @param normalSide The account's normal balance side.
 * @param contra Whether the account is a contra account.
 * @param currency The ledger currency.
 * @param fromDate The start of the requested date range.
 * @param toDate The end of the requested date range.
 * @param openingBalance The balance at the start of the range.
 * @param openingBalanceSide The side of the opening balance.
 * @param totalDebits The total debits in the range.
 * @param totalCredits The total credits in the range.
 * @param netChange The net balance change in the range.
 * @param closingBalance The balance at the end of the range.
 * @param closingBalanceSide The side of the closing balance.
 * @param totalTransactionCount The number of transactions in the range.
 * @param entries The ledger entry lines.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record AccountLedgerResponse(
        String tenantId,
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        NormalSide normalSide,
        boolean contra,
        String currency,
        Instant fromDate,
        Instant toDate,
        BigDecimal openingBalance,
        NormalSide openingBalanceSide,
        BigDecimal totalDebits,
        BigDecimal totalCredits,
        BigDecimal netChange,
        BigDecimal closingBalance,
        NormalSide closingBalanceSide,
        int totalTransactionCount,
        List<AccountLedgerEntryLine> entries
) {
    /**
     * Validates required ledger identity and date fields and normalizes nullable
     * totals and entries.
     */
    public AccountLedgerResponse {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(accountId, "accountId is required");
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(accountName, "accountName is required");
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(fromDate, "fromDate is required");
        Objects.requireNonNull(toDate, "toDate is required");

        openingBalance = openingBalance != null ? openingBalance : BigDecimal.ZERO;
        totalDebits = totalDebits != null ? totalDebits : BigDecimal.ZERO;
        totalCredits = totalCredits != null ? totalCredits : BigDecimal.ZERO;
        netChange = netChange != null ? netChange : BigDecimal.ZERO;
        closingBalance = closingBalance != null ? closingBalance : BigDecimal.ZERO;
        entries = entries != null ? List.copyOf(entries) : Collections.emptyList();
    }
}