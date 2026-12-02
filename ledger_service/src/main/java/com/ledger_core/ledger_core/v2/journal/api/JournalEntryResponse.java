package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.domain.JournalEntry;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * API representation of a journal entry and its lines.
 *
 * @param id               The persisted entry identifier.
 * @param entryNumber      The tenant-scoped business entry number.
 * @param reference        The external reference.
 * @param sourceType       The entry source.
 * @param status           The entry lifecycle status.
 * @param postingDate      The posting timestamp.
 * @param transactionDate  The transaction timestamp.
 * @param description      The entry description.
 * @param periodId         The accounting period identifier.
 * @param reversalOfEntryId The identifier of the entry this reverses.
 * @param reversedByEntryId The identifier of the entry that reverses this entry.
 * @param idempotencyKey   The key used to prevent duplicate posting.
 * @param lines            The entry's debit and credit lines.
 * @param totalAmount      The total debit amount.
 * @param createdAt        The entry creation timestamp.
 * @param createdBy        The actor who created the entry.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalEntryResponse(
        String id,
        String entryNumber,
        String reference,
        String sourceType,
        EntryStatus status,
        Instant postingDate,
        Instant transactionDate,
        String description,
        String periodId,
        String reversalOfEntryId,
        String reversedByEntryId,
        String idempotencyKey,
        List<JournalLineResponse> lines,
        BigDecimal totalAmount,
        Instant createdAt,
        String createdBy
) {
    /**
     * Maps a journal domain entry to its API representation.
     *
     * @param entry The domain entry.
     * @return The corresponding response.
     */
    public static JournalEntryResponse fromDomain(JournalEntry entry) {
        return new JournalEntryResponse(
                entry.id(),
                entry.entryNumber(),
                entry.reference(),
                entry.sourceType(),
                entry.status(),
                entry.postingDate(),
                entry.transactionDate(),
                entry.description(),
                entry.periodId(),
                entry.reversalOfEntryId(),
                entry.reversedByEntryId(),
                entry.idempotencyKey(),
                entry.lines().stream().map(JournalLineResponse::fromDomain).toList(),
                entry.totalAmount().value(),
                entry.createdAt(),
                entry.createdBy()
        );
    }
}
