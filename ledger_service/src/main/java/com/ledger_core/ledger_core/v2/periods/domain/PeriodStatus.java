package com.ledger_core.ledger_core.v2.periods.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Lifecycle states and posting permissions for an accounting period.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
public enum PeriodStatus {

    /**
     * Period is active and accepting normal journal postings.
     */
    OPEN(true, true),

    /**
     * Soft close (typically at month-end). Normal transactional posting is blocked,
     * but adjusting journal entries (accruals, corrections) may be posted by authorized roles.
     */
    ADJUSTING(false, true),

    /**
     * Hard close. Posting is completely prohibited. Can be reopened only with formal audit authorization.
     */
    CLOSED(false, false),

    /**
     * Permanently sealed (e.g., after annual audit sign-off and tax filing).
     * Cannot be reopened under any circumstances.
     */
    LOCKED(false, false);

    private final boolean allowsStandardPosting;
    private final boolean allowsAdjustingPosting;

    /**
     * Defines the posting permissions associated with a period state.
     *
     * @param allowsStandardPosting Whether standard entries are permitted.
     * @param allowsAdjustingPosting Whether adjusting entries are permitted.
     */
    PeriodStatus(boolean allowsStandardPosting, boolean allowsAdjustingPosting) {
        this.allowsStandardPosting = allowsStandardPosting;
        this.allowsAdjustingPosting = allowsAdjustingPosting;
    }

    /**
     * Checks whether standard journal entries are permitted.
     *
     * @return {@code true} if standard postings are allowed.
     */
    public boolean allowsStandardPosting() {
        return allowsStandardPosting;
    }

    /**
     * Checks whether adjusting journal entries are permitted.
     *
     * @return {@code true} if adjusting postings are allowed.
     */
    public boolean allowsAdjustingPosting() {
        return allowsAdjustingPosting;
    }

    /**
     * Checks whether any type of journal posting is permitted.
     *
     * @return {@code true} if standard or adjusting postings are allowed.
     */
    public boolean allowsAnyPosting() {
        return allowsStandardPosting || allowsAdjustingPosting;
    }

    /**
     * Parses a status name without regard to case or surrounding whitespace.
     *
     * @param rawValue The status name to parse.
     * @return The matching status, or empty if the input is blank or unknown.
     */
    public static Optional<PeriodStatus> fromString(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(status -> status.name().equalsIgnoreCase(rawValue.trim()))
                .findFirst();
    }
}