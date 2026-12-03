package com.ledger_core.ledger_core.v2.shared.exceptions;

import java.math.BigDecimal;

/**
 * Indicates that a v2 journal entry's debit and credit totals do not balance.
 *
 * @author amanfoundongithub
 * @version 2.1.4
 */
public class ImbalancedEntryException extends DomainException {

    /**
     * Creates an exception describing the unequal journal totals.
     *
     * @param totalDebits The total debit amount.
     * @param totalCredits The total credit amount.
     */
    public ImbalancedEntryException(BigDecimal totalDebits, BigDecimal totalCredits) {
        super("Journal entry is imbalanced: totalDebits=" + totalDebits + ", totalCredits=" + totalCredits);
    }
}
