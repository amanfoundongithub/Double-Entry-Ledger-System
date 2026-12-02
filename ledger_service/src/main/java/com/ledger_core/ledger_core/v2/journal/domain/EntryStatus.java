package com.ledger_core.ledger_core.v2.journal.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Represents the lifecycle status of a journal entry.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public enum EntryStatus {

    /**
     * Entry is being authored or reviewed. Can be edited or discarded.
     * Does not affect account balances or trial balance reports.
     */
    DRAFT(false),

    /**
     * Entry submitted for multi-party review/approval (Maker-Checker pattern).
     */
    PENDING_APPROVAL(false),

    /**
     * Immutable posted entry. Balances are officially updated in the ledger.
     * Cannot be modified; can only be reversed.
     */
    POSTED(true),

    /**
     * Entry has been nullified by a balancing reversal entry.
     */
    REVERSED(true);

    private final boolean affectsBalances;

    EntryStatus(boolean affectsBalances) {
        this.affectsBalances = affectsBalances;
    }

    /**
     * Indicates whether entries in this status affect account balances.
     *
     * @return True if this status affects balances.
     */
    public boolean affectsBalances() {
        return affectsBalances;
    }

    /**
     * Parses a status name without regard to case or surrounding whitespace.
     *
     * @param rawValue The status value to parse.
     * @return The matching status, or an empty optional if the value is null, blank, or unknown.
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