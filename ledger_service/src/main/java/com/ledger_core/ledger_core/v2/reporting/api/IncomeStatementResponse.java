package com.ledger_core.ledger_core.v2.reporting.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Income statement lines and calculated revenue, expense, and income totals.
 *
 * @param tenantId The owning tenant.
 * @param currency The report currency.
 * @param startDate The inclusive start of the reporting range.
 * @param endDate The exclusive end of the reporting range.
 * @param operatingRevenues Operating revenue lines.
 * @param costOfGoodsSold Cost of goods sold lines.
 * @param grossProfit Gross profit.
 * @param operatingExpenses Operating expense lines.
 * @param operatingIncome Operating income.
 * @param nonOperatingItems Non-operating income and expense lines.
 * @param totalRevenue Total revenue.
 * @param totalExpenses Total expenses.
 * @param netIncome Net income.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record IncomeStatementResponse(
        String tenantId,
        String currency,
        Instant startDate,
        Instant endDate,
        List<StatementLine> operatingRevenues,
        List<StatementLine> costOfGoodsSold,
        BigDecimal grossProfit,
        List<StatementLine> operatingExpenses,
        BigDecimal operatingIncome,
        List<StatementLine> nonOperatingItems,
        BigDecimal totalRevenue,
        BigDecimal totalExpenses,
        BigDecimal netIncome
) {
    /**
     * Validates report identity and date fields, and normalizes nullable lists
     * and totals.
     */
    public IncomeStatementResponse {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");

        operatingRevenues = operatingRevenues != null ? List.copyOf(operatingRevenues) : Collections.emptyList();
        costOfGoodsSold = costOfGoodsSold != null ? List.copyOf(costOfGoodsSold) : Collections.emptyList();
        operatingExpenses = operatingExpenses != null ? List.copyOf(operatingExpenses) : Collections.emptyList();
        nonOperatingItems = nonOperatingItems != null ? List.copyOf(nonOperatingItems) : Collections.emptyList();

        totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        totalExpenses = totalExpenses != null ? totalExpenses : BigDecimal.ZERO;
        grossProfit = grossProfit != null ? grossProfit : BigDecimal.ZERO;
        operatingIncome = operatingIncome != null ? operatingIncome : BigDecimal.ZERO;
        netIncome = netIncome != null ? netIncome : totalRevenue.subtract(totalExpenses);
    }
}