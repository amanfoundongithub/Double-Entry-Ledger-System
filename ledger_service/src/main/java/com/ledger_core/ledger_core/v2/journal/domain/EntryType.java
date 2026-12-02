package com.ledger_core.ledger_core.v2.journal.domain;

/**
 * Classifies journal entries by their accounting purpose.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public enum EntryType {
    /** Regular day-to-day transaction (invoices, receipts, transfers). */
    STANDARD,
    /** Period-end adjustments (accruals, prepayments, depreciation). */
    ADJUSTING,
    /** Auto-reversing accruals from previous fiscal periods. */
    REVERSING,
    /** Fiscal year-end close entries zeroing out temporary accounts to retained earnings. */
    CLOSING
}