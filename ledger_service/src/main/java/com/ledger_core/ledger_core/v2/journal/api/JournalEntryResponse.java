package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import com.ledger_core.ledger_core.v2.journal.domain.JournalEntry;
import com.ledger_core.ledger_core.v2.journal.domain.JournalLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * API representation of a journal entry and its lines.
 *
 * @param id                The persisted entry identifier.
 * @param version           The persistence version.
 * @param tenantId          The owning tenant.
 * @param entryNumber       The tenant-scoped business entry number.
 * @param reference         The external reference.
 * @param sourceType        The entry source.
 * @param entryType         The entry purpose.
 * @param status            The entry lifecycle status.
 * @param postingDate       The posting timestamp.
 * @param transactionDate   The transaction timestamp.
 * @param description       The entry description.
 * @param periodId          The accounting period identifier.
 * @param reversalOfEntryId The identifier of the entry this reverses.
 * @param reversedByEntryId The identifier of the entry that reverses this.
 * @param idempotencyKey    The key used to prevent duplicate posting.
 * @param currency          The ISO-4217 currency code.
 * @param totalAmount       The total debit amount.
 * @param lines             The entry's debit and credit lines.
 * @param metadata          Additional entry metadata.
 * @param createdAt         The entry creation timestamp.
 * @param createdBy         The actor who created the entry.
 * @param updatedAt         The last update timestamp.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalEntryResponse(
        String id,
        Long version,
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
        BigDecimal totalAmount,
        List<JournalLineResponse> lines,
        Map<String, String> metadata,
        Instant createdAt,
        String createdBy,
        Instant updatedAt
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
                entry.totalAmount().value(),
                entry.lines().stream().map(JournalLineResponse::fromDomain).toList(),
                entry.metadata(),
                entry.createdAt(),
                entry.createdBy(),
                entry.updatedAt()
        );
    }

    /**
     * API representation of a journal line.
     *
     * @param lineNumber       The one-based line position.
     * @param accountId        The account identifier.
     * @param accountCode      The account code.
     * @param accountName      The account display name.
     * @param accountType      The account category.
     * @param debitAmount      The debit amount.
     * @param creditAmount     The credit amount.
     * @param memo             The line description.
     * @param cashFlowCategory The cash-flow classification.
     * @param metadata         Additional line metadata.
     */
    public record JournalLineResponse(
            int lineNumber,
            String accountId,
            String accountCode,
            String accountName,
            AccountType accountType,
            BigDecimal debitAmount,
            BigDecimal creditAmount,
            String memo,
            CashFlowCategory cashFlowCategory,
            Map<String, String> metadata
    ) {
        /**
         * Maps a journal domain line to its API representation.
         *
         * @param line The domain line.
         * @return The corresponding response.
         */
        public static JournalLineResponse fromDomain(JournalLine line) {
            return new JournalLineResponse(
                    line.lineNumber(),
                    line.accountId(),
                    line.accountCode(),
                    line.accountName(),
                    line.accountType(),
                    line.debitAmount().value(),
                    line.creditAmount().value(),
                    line.memo(),
                    line.cashFlowCategory(),
                    line.metadata()
            );
        }
    }
}
