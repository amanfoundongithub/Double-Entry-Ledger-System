package com.ledger_core.ledger_core.v2.journal.api;

/**
 * Request data for reversing a posted journal entry.
 *
 * @param tenantId       The tenant that owns the entries.
 * @param targetEntryId  The identifier of the entry to reverse.
 * @param periodId       The reversal accounting period, or {@code null} to
 *                       resolve it from the current date.
 * @param idempotencyKey The key used to prevent duplicate reversal.
 * @param reason         The reason for the reversal.
 * @param actor          The actor creating the reversal.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record ReverseJournalEntryCommand(
        String tenantId,
        String targetEntryId,
        String periodId,
        String idempotencyKey,
        String reason,
        String actor
) {
}