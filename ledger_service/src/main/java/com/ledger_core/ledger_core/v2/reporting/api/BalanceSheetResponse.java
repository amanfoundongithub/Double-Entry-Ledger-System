package com.ledger_core.ledger_core.v2.reporting.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Balance sheet totals and account lines as of a specified date.
 *
 * @param tenantId The owning tenant.
 * @param currency The report currency.
 * @param asOfDate The date at which balances are calculated.
 * @param assets Asset account lines.
 * @param liabilities Liability account lines.
 * @param equity Equity account lines.
 * @param totalAssets The total assets.
 * @param totalLiabilities The total liabilities.
 * @param totalContributedEquity The total contributed equity.
 * @param cumulativeUnclosedNetIncome Cumulative net income not yet closed to equity.
 * @param totalEquityAndNetIncome Total equity including unclosed net income.
 * @param totalLiabilitiesAndEquity Total liabilities and equity.
 * @param outOfBalanceDifference The absolute difference between assets and liabilities plus equity.
 * @param balanced Whether the balance sheet balances.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record BalanceSheetResponse(
        String tenantId,
        String currency,
        Instant asOfDate,
        List<StatementLine> assets,
        List<StatementLine> liabilities,
        List<StatementLine> equity,
        BigDecimal totalAssets,
        BigDecimal totalLiabilities,
        BigDecimal totalContributedEquity,
        BigDecimal cumulativeUnclosedNetIncome,
        BigDecimal totalEquityAndNetIncome,
        BigDecimal totalLiabilitiesAndEquity,
        BigDecimal outOfBalanceDifference,
        boolean balanced
) {
    /**
     * Validates report identity fields, normalizes nullable totals and lists,
     * and calculates the derived totals and balance status.
     */
    public BalanceSheetResponse {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(asOfDate, "asOfDate is required");

        assets = assets != null ? List.copyOf(assets) : Collections.emptyList();
        liabilities = liabilities != null ? List.copyOf(liabilities) : Collections.emptyList();
        equity = equity != null ? List.copyOf(equity) : Collections.emptyList();

        totalAssets = totalAssets != null ? totalAssets : BigDecimal.ZERO;
        totalLiabilities = totalLiabilities != null ? totalLiabilities : BigDecimal.ZERO;
        totalContributedEquity = totalContributedEquity != null ? totalContributedEquity : BigDecimal.ZERO;
        cumulativeUnclosedNetIncome = cumulativeUnclosedNetIncome != null ? cumulativeUnclosedNetIncome : BigDecimal.ZERO;
        
        totalEquityAndNetIncome = totalContributedEquity.add(cumulativeUnclosedNetIncome);
        totalLiabilitiesAndEquity = totalLiabilities.add(totalEquityAndNetIncome);

        outOfBalanceDifference = totalAssets.subtract(totalLiabilitiesAndEquity).abs();
        balanced = outOfBalanceDifference.compareTo(BigDecimal.ZERO) == 0;
    }
}