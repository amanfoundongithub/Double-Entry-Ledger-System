package com.ledger_core.ledger_core.v2.accounts.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The category used to classify cash and cash-equivalent transactions in the
 * Statement of Cash Flows.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public enum CashFlowCategory {
    
    OPERATING(true),
    INVESTING(true),
    FINANCING(true),
    NONE(false);

    private final boolean reportable;

    CashFlowCategory(boolean reportable) {
        this.reportable = reportable;
    }

    /**
     * Indicates whether this category impacts the Statement of Cash Flows.
     *
     * @return True if this category is reported in the Statement of Cash Flows.
     */
    public boolean isReportable() {
        return reportable;
    }

    /**
     * Safe, case-insensitive factory lookup for API payloads, CSV parsing, and database mapping.
     *
     * @param rawValue The cash flow category string to parse.
     * @return The matching category, or an empty optional when no match exists.
     */
    public static Optional<CashFlowCategory> fromString(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(category -> category.name().equalsIgnoreCase(rawValue.trim()))
                .findFirst();
    }
}
