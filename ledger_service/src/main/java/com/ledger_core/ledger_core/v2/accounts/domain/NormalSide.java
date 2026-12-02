package com.ledger_core.ledger_core.v2.accounts.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The normal side of an account in the ledger for the double entry system. We
 * can assign them for all kinds of accounts, and this will help us for classifying
 * the accounts.
 * 
 * @author amanfoundongithub
 * @version 2.1.0
 */
public enum NormalSide {

    DEBIT,
    CREDIT;

    /**
     * Gets opposite of the current side for calculation when calculating the 
     * financial statements.
     * 
     * @return The opposite side of the current one.
     */
    public NormalSide opposite() {
        return this == DEBIT ? CREDIT : DEBIT;
    }

    /**
     * Gets the sign of the entry for calculation purposes. Helpful for calculating
     * the net without using branching logic.
     * 
     * @param entrySide The side of the entry
     * @return The multiplier (+1/-1) representing the factor for calculation.
     */
    public int signFor(NormalSide entrySide) {
        if(entrySide == null) {
            throw new IllegalArgumentException("FATAL: Entry Side cannot be empty!");
        }
        return this == entrySide ? 1 : -1;
    }

    /**
     * Checks for equality of the current with the other entry.
     * 
     * @param other The other to compare to
     * @return The boolean result of comparison.
     */
    public boolean isSame(NormalSide other) {
        return this == other;
    }

    /**
     * Safe string parsing for API/file ingest (case-insensitive).
     * 
     * @param normalSide The normal side string to parse.
     * @return The optional parameter for the normal side. 
     */
    public static Optional<NormalSide> fromString(String normalSide) {
        if(normalSide == null || normalSide.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                    .filter(side -> side.name().equalsIgnoreCase(normalSide.trim()))
                    .findFirst();
    }

}
