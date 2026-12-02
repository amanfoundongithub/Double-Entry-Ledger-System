package com.ledger_core.ledger_core.v2.reporting.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Cash-flow statement totals, categorized activities, and reconciliation.
 *
 * @param tenantId The owning tenant.
 * @param currency The report currency.
 * @param startDate The inclusive start of the reporting range.
 * @param endDate The exclusive end of the reporting range.
 * @param operatingActivities Operating activity lines.
 * @param investingActivities Investing activity lines.
 * @param financingActivities Financing activity lines.
 * @param netOperatingCashFlow Net cash flow from operating activities.
 * @param netInvestingCashFlow Net cash flow from investing activities.
 * @param netFinancingCashFlow Net cash flow from financing activities.
 * @param netCashChange The net cash change during the range.
 * @param beginningCashBalance Cash balance at the start of the range.
 * @param endingCashBalanceCalculated Calculated cash balance at the end of the range.
 * @param actualCashBalanceAtClose Actual cash balance at the end of the range.
 * @param reconciliationVariance The absolute difference between calculated and actual closing cash.
 * @param reconciled Whether the calculated and actual closing cash balances match.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record CashFlowStatementResponse(
        String tenantId,
        String currency,
        Instant startDate,
        Instant endDate,
        List<CashFlowLine> operatingActivities,
        List<CashFlowLine> investingActivities,
        List<CashFlowLine> financingActivities,
        BigDecimal netOperatingCashFlow,
        BigDecimal netInvestingCashFlow,
        BigDecimal netFinancingCashFlow,
        BigDecimal netCashChange,
        BigDecimal beginningCashBalance,
        BigDecimal endingCashBalanceCalculated,
        BigDecimal actualCashBalanceAtClose,
        BigDecimal reconciliationVariance,
        boolean reconciled
) {
    /**
     * Validates report identity and date fields, normalizes nullable values,
     * and calculates cash flow and reconciliation totals.
     */
    public CashFlowStatementResponse {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");

        operatingActivities = operatingActivities != null ? List.copyOf(operatingActivities) : Collections.emptyList();
        investingActivities = investingActivities != null ? List.copyOf(investingActivities) : Collections.emptyList();
        financingActivities = financingActivities != null ? List.copyOf(financingActivities) : Collections.emptyList();

        netOperatingCashFlow = netOperatingCashFlow != null ? netOperatingCashFlow : BigDecimal.ZERO;
        netInvestingCashFlow = netInvestingCashFlow != null ? netInvestingCashFlow : BigDecimal.ZERO;
        netFinancingCashFlow = netFinancingCashFlow != null ? netFinancingCashFlow : BigDecimal.ZERO;

        netCashChange = netOperatingCashFlow.add(netInvestingCashFlow).add(netFinancingCashFlow);
        beginningCashBalance = beginningCashBalance != null ? beginningCashBalance : BigDecimal.ZERO;
        endingCashBalanceCalculated = beginningCashBalance.add(netCashChange);
        actualCashBalanceAtClose = actualCashBalanceAtClose != null ? actualCashBalanceAtClose : endingCashBalanceCalculated;

        reconciliationVariance = endingCashBalanceCalculated.subtract(actualCashBalanceAtClose).abs();
        reconciled = reconciliationVariance.compareTo(BigDecimal.ZERO) == 0;
    }
}