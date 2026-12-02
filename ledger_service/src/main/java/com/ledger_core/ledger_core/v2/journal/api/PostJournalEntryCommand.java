package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.journal.domain.EntryType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Request data for posting a journal entry.
 *
 * @param tenantId        The tenant that owns the entry.
 * @param reference       An optional external reference.
 * @param sourceType      The entry source.
 * @param entryType       The entry purpose.
 * @param postingDate     The posting timestamp, or {@code null} for now.
 * @param transactionDate The transaction timestamp, or {@code null} to use the
 *                        posting timestamp.
 * @param description     The entry description.
 * @param periodId        The accounting period, or {@code null} to resolve it
 *                        from the posting date.
 * @param idempotencyKey  The key used to prevent duplicate posting.
 * @param currency        The ISO-4217 currency code.
 * @param lines           The debit and credit lines to post.
 * @param metadata        Additional entry metadata.
 * @param actor           The actor creating the entry.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record PostJournalEntryCommand(
        String tenantId,
        String reference,
        String sourceType,
        EntryType entryType,
        Instant postingDate,
        Instant transactionDate,
        String description,
        String periodId,
        String idempotencyKey,
        String currency,
        List<PostJournalLineCommand> lines,
        Map<String, String> metadata,
        String actor
) {
}