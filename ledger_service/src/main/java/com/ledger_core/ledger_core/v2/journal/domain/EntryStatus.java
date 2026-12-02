package com.ledger_core.ledger_core.v2.journal.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Represents the lifecycle status of a version 2 journal entry and whether it
 * affects account balances.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
public enum EntryStatus {

    /**
     * Entry is an unposted working draft. Does not affect trial balance or account balances.
     */
    DRAFT(false),

    /**
     * Immutable posted entry. Officially updates ledger balances.
     */
    POSTED(true),

    /**
     * Entry has been nullified by a balanced reversal entry.
     */
    REVERSED(true);

    private final boolean affectsBalances;

    EntryStatus(boolean affectsBalances) {
        this.affectsBalances = affectsBalances;
    }

    /**
     * Indicates whether entries in this status affect account balances.
     *
     * @return True if entries in this status affect balances.
     */
    public boolean affectsBalances() {
        return affectsBalances;
    }

    /**
     * Parses a status name without regard to case or surrounding whitespace.
     *
     * @param rawValue The status value to parse.
     * @return The matching status, or an empty optional if the value is null,
     *         blank, or unknown.
     */
    public static Optional<EntryStatus> fromString(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(status -> status.name().equalsIgnoreCase(rawValue.trim()))
                .findFirst();
    }
    
}