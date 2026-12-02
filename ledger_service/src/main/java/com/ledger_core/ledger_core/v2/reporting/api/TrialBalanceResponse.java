package com.ledger_core.ledger_core.v2.reporting.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Trial balance rows and debit-credit totals as of a specified date.
 *
 * @param tenantId The owning tenant.
 * @param currency The report currency.
 * @param asOfDate The date at which balances are calculated.
 * @param periodId The accounting period identifier.
 * @param rows The account balance rows.
 * @param totalDebitBalances The total debit balances.
 * @param totalCreditBalances The total credit balances.
 * @param difference The absolute difference between debit and credit totals.
 * @param balanced Whether debit and credit totals match.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record TrialBalanceResponse(
        String tenantId,
        String currency,
        Instant asOfDate,
        String periodId,
        List<TrialBalanceRow> rows,
        BigDecimal totalDebitBalances,
        BigDecimal totalCreditBalances,
        BigDecimal difference,
        boolean balanced
) {
    /**
     * Validates report identity fields, normalizes nullable rows and totals, and
     * derives the difference and balance status.
     */
    public TrialBalanceResponse {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(asOfDate, "asOfDate is required");
        rows = rows != null ? List.copyOf(rows) : Collections.emptyList();
        totalDebitBalances = totalDebitBalances != null ? totalDebitBalances : BigDecimal.ZERO;
        totalCreditBalances = totalCreditBalances != null ? totalCreditBalances : BigDecimal.ZERO;
        difference = totalDebitBalances.subtract(totalCreditBalances).abs();
        balanced = difference.compareTo(BigDecimal.ZERO) == 0;
    }
}