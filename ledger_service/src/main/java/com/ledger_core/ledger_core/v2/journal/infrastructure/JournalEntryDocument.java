package com.ledger_core.ledger_core.v2.journal.infrastructure;

import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import com.ledger_core.ledger_core.v2.journal.domain.JournalEntry;
import com.ledger_core.ledger_core.v2.journal.domain.JournalLine;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * MongoDB persistence representation of a journal entry.
 *
 * @param id                The persisted entry identifier.
 * @param version           The optimistic-locking version.
 * @param tenantId          The owning tenant.
 * @param entryNumber       The tenant-scoped business entry number.
 * @param reference         An optional external or descriptive reference.
 * @param sourceType        The source of the entry.
 * @param entryType         The entry purpose.
 * @param status            The lifecycle status.
 * @param postingDate       The date the entry posts to the ledger.
 * @param transactionDate   The date of the underlying transaction.
 * @param description       The entry description.
 * @param periodId          The accounting period identifier.
 * @param reversalOfEntryId The identifier of the entry this reverses, if any.
 * @param reversedByEntryId The identifier of the entry that reverses this
 *                          entry, if any.
 * @param idempotencyKey    The key used to prevent duplicate posting.
 * @param currency          The ISO-4217 currency code.
 * @param lines             The persisted journal lines.
 * @param totalAmount       The persisted total amount.
 * @param metadata          Additional entry metadata.
 * @param createdAt         The entry creation timestamp.
 * @param createdBy         The actor who created the entry.
 * @param updatedAt         The last update timestamp.
 * @author amanfoundongithub
 * @version 2.1.1
 */
@Document(collection = "journal_entries_v2")
@CompoundIndexes({
        // Scoped uniqueness per tenant
        @CompoundIndex(name = "idx_tenant_entry_number", def = "{'tenantId': 1, 'entryNumber': 1}", unique = true),
        @CompoundIndex(name = "idx_tenant_idempotency", def = "{'tenantId': 1, 'idempotencyKey': 1}", unique = true),

        // Subledger queries (critical for getAccountLedger queries)
        @CompoundIndex(name = "idx_tenant_account_posting", def = "{'tenantId': 1, 'lines.accountId': 1, 'postingDate': 1}"),

        // Period-end review & audit timeline indices
        @CompoundIndex(name = "idx_tenant_period_posting", def = "{'tenantId': 1, 'periodId': 1, 'postingDate': -1}"),
        @CompoundIndex(name = "idx_tenant_status_posting", def = "{'tenantId': 1, 'status': 1, 'postingDate': -1}")
})
public record JournalEntryDocument(
        @Id String id,
        @Version Long version,
        String tenantId,
        String entryNumber,
        String reference,
        String sourceType,
        EntryType entryType,
        EntryStatus status,
        Instant postingDate,
        Instant transactionDate,
        String description,
        String periodId,
        String reversalOfEntryId,
        String reversedByEntryId,
        String idempotencyKey,
        String currency,
        List<JournalLineDocument> lines,
        BigDecimal totalAmount,
        Map<String, String> metadata,
        @CreatedDate Instant createdAt,
        @CreatedBy String createdBy,
        @LastModifiedDate Instant updatedAt) {
    /**
     * Converts a domain journal entry into its persistence representation.
     *
     * @param entry The domain entry to convert.
     * @return The corresponding persistence document.
     */
    public static JournalEntryDocument fromDomain(JournalEntry entry) {
        return new JournalEntryDocument(
                entry.id(),
                entry.version(),
                entry.tenantId(),
                entry.entryNumber(),
                entry.reference(),
                entry.sourceType(),
                entry.entryType(),
                entry.status(),
                entry.postingDate(),
                entry.transactionDate(),
                entry.description(),
                entry.periodId(),
                entry.reversalOfEntryId(),
                entry.reversedByEntryId(),
                entry.idempotencyKey(),
                entry.currency(),
                entry.lines().stream().map(JournalLineDocument::fromDomain).toList(),
                entry.totalAmount().value(),
                entry.metadata() != null ? Map.copyOf(entry.metadata()) : Collections.emptyMap(),
                entry.createdAt(),
                entry.createdBy(),
                entry.updatedAt());
    }

    /**
     * Converts this persistence representation into a domain journal entry.
     *
     * @return The corresponding domain entry.
     */
    public JournalEntry toDomain() {
        List<JournalLine> domainLines = lines != null
                ? lines.stream().map(JournalLineDocument::toDomain).toList()
                : Collections.emptyList();

        return new JournalEntry(
                id,
                version,
                tenantId,
                entryNumber,
                reference,
                sourceType,
                entryType,
                status,
                postingDate,
                transactionDate,
                description,
                periodId,
                reversalOfEntryId,
                reversedByEntryId,
                idempotencyKey,
                currency,
                domainLines,
                MonetaryAmount.of(totalAmount),
                metadata != null ? Map.copyOf(metadata) : Collections.emptyMap(),
                createdAt,
                createdBy,
                updatedAt);
    }
}