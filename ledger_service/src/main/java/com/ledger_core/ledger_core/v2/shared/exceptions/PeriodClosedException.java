package com.ledger_core.ledger_core.v2.shared.exceptions;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;

/**
 * Indicates that posting is prohibited because an accounting period is closed
 * or permanently locked.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
public class PeriodClosedException extends DomainException {

    private final String periodCode;
    private final String status;

    /**
     * Creates an exception describing the period and its current status.
     *
     * @param periodCode The accounting period code.
     * @param status The period status that prevents posting.
     */
    public PeriodClosedException(String periodCode, String status) {
        super(String.format("Accounting period '%s' is %s. Postings are prohibited.", periodCode, status));
        this.periodCode = periodCode;
        this.status = status;
    }

    /**
     * Returns the code of the period that rejected posting.
     *
     * @return The accounting period code.
     */
    public String getPeriodCode() {
        return periodCode;
    }

    /**
     * Returns the status that caused posting to be rejected.
     *
     * @return The period status name.
     */
    public String getStatus() {
        return status;
    }
}