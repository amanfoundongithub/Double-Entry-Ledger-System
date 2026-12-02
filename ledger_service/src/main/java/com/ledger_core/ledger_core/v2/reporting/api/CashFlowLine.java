package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Cash inflow, outflow, and net impact for one account.
 *
 * @param accountId The account identifier.
 * @param accountCode The account code.
 * @param accountName The account display name.
 * @param category The cash-flow category.
 * @param inflowAmount The total cash inflow.
 * @param outflowAmount The total cash outflow.
 * @param netCashImpact The net cash impact.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record CashFlowLine(
        String accountId,
        String accountCode,
        String accountName,
        CashFlowCategory category,
        BigDecimal inflowAmount,
        BigDecimal outflowAmount,
        BigDecimal netCashImpact
) {
    /**
     * Validates account details and normalizes nullable cash amounts.
     */
    public CashFlowLine {
        Objects.requireNonNull(accountId, "accountId is required");
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(accountName, "accountName is required");
        Objects.requireNonNull(category, "category is required");

        inflowAmount = inflowAmount != null ? inflowAmount : BigDecimal.ZERO;
        outflowAmount = outflowAmount != null ? outflowAmount : BigDecimal.ZERO;
        netCashImpact = netCashImpact != null ? netCashImpact : inflowAmount.subtract(outflowAmount);
    }
}