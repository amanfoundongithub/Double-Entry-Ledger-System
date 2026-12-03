package com.ledger_core.ledger_core.v2.journal.domain;

import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.shared.exceptions.ImbalancedEntryException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An immutable, balanced journal entry with its lines, lifecycle state, and
 * reversal references.
 *
 * @param id                The persisted entry identifier.
 * @param version           The persistence version used for optimistic locking.
 * @param tenantId          The owning tenant.
 * @param entryNumber       The tenant-scoped business entry number.
 * @param reference         An optional external or descriptive reference.
 * @param sourceType        The source of the entry, defaulting to
 *                          {@code MANUAL}.
 * @param entryType         The entry purpose, defaulting to
 *                          {@link EntryType#STANDARD}.
 * @param status            The lifecycle status of the entry.
 * @param postingDate       The date the entry posts to the ledger.
 * @param transactionDate   The date of the underlying transaction.
 * @param description       The entry description.
 * @param periodId          The accounting period identifier.
 * @param reversalOfEntryId The identifier of the entry this reverses, if any.
 * @param reversedByEntryId The identifier of the entry that reverses this
 *                          entry, if any.
 * @param idempotencyKey    The key used to prevent duplicate posting.
 * @param currency          The ISO-4217 currency code.
 * @param lines             The balanced debit and credit lines.
 * @param totalAmount       The total debit amount, computed from the lines.
 * @param metadata          Additional entry metadata.
 * @param createdAt         The entry creation timestamp.
 * @param createdBy         The actor who created the entry.
 * @param updatedAt         The last update timestamp.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalEntry(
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
        List<JournalLine> lines,
        MonetaryAmount totalAmount,
        Map<String, String> metadata,
        Instant createdAt,
        String createdBy,
        Instant updatedAt) {
    private static final Pattern ENTRY_NUMBER_PATTERN = Pattern.compile("^[A-Za-z0-9._\\-]{1,64}$");

    /**
     * Validates required fields, normalizes optional values, sorts lines, and
     * verifies that debit and credit totals balance.
     *
     * @throws DomainException          If required entry data, currency, entry
     *                                  number,
     *                                  line count, or line numbering is invalid.
     * @throws ImbalancedEntryException If debit and credit totals differ.
     */
    public JournalEntry {
        Objects.requireNonNull(tenantId, "tenantId is required");
        validateEntryNumber(entryNumber);
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(postingDate, "postingDate is required");
        Objects.requireNonNull(transactionDate, "transactionDate is required");
        Objects.requireNonNull(periodId, "periodId is required");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey is required");
        currency = validateCurrency(currency);

        entryType = entryType != null ? entryType : EntryType.STANDARD;
        sourceType = (sourceType != null && !sourceType.isBlank()) ? sourceType.trim().toUpperCase() : "MANUAL";
        metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();

        lines = validateAndSortLines(lines);

        MonetaryAmount computedDebits = totalDebits(lines);
        MonetaryAmount computedCredits = totalCredits(lines);

        if (computedDebits.compareTo(computedCredits) != 0) {
            throw new ImbalancedEntryException(computedDebits.value(), computedCredits.value());
        }

        totalAmount = computedDebits;
    }

    /**
     * Calculates the sum of debit amounts across journal lines.
     *
     * @param lines The journal lines to total.
     * @return The total debit amount.
     */
    public static MonetaryAmount totalDebits(List<JournalLine> lines) {
        return lines.stream()
                .map(JournalLine::debitAmount)
                .reduce(MonetaryAmount.ZERO, MonetaryAmount::add);
    }

    /**
     * Calculates the sum of credit amounts across journal lines.
     *
     * @param lines The journal lines to total.
     * @return The total credit amount.
     */
    public static MonetaryAmount totalCredits(List<JournalLine> lines) {
        return lines.stream()
                .map(JournalLine::creditAmount)
                .reduce(MonetaryAmount.ZERO, MonetaryAmount::add);
    }

    /**
     * Creates a copy of this entry marked as reversed and linked to its reversal.
     *
     * @param reversingEntryId The identifier of the reversing entry.
     * @param now              The time the entry is marked reversed.
     * @return The updated entry.
     * @throws DomainException If this entry is not posted or is already reversed.
     */
    public JournalEntry markReversed(String reversingEntryId, Instant now) {
        Objects.requireNonNull(reversingEntryId, "reversingEntryId is required");
        if (this.status != EntryStatus.POSTED) {
            throw new DomainException("Only POSTED entries can be marked as reversed. Current status: " + this.status);
        }
        if (this.reversedByEntryId != null) {
            throw new DomainException(
                    "JournalEntry '" + this.entryNumber + "' is already reversed by: " + this.reversedByEntryId);
        }

        return new JournalEntry(
                this.id,
                this.version,
                this.tenantId,
                this.entryNumber,
                this.reference,
                this.sourceType,
                this.entryType,
                EntryStatus.REVERSED,
                this.postingDate,
                this.transactionDate,
                this.description,
                this.periodId,
                this.reversalOfEntryId,
                reversingEntryId,
                this.idempotencyKey,
                this.currency,
                this.lines,
                this.totalAmount,
                this.metadata,
                this.createdAt,
                this.createdBy,
                Objects.requireNonNull(now, "updatedAt (now) is required"));
    }

    /**
     * Creates a balanced counter-entry by reversing the debit and credit sides.
     *
     * @param newEntryNumber    The business entry number for the reversal.
     * @param newIdempotencyKey The idempotency key for the reversal.
     * @param reason            The reason for the reversal.
     * @param actor             The actor creating the reversal.
     * @param now               The timestamp for the reversal.
     * @return The new posted reversal entry.
     * @throws DomainException If this entry is not posted.
     */
    public JournalEntry buildReversal(
            String newEntryNumber,
            String newIdempotencyKey,
            String reason,
            String actor,
            Instant now) {
        if (this.status != EntryStatus.POSTED) {
            throw new DomainException("Cannot reverse an entry with status: " + this.status);
        }

        List<JournalLine> reversedLines = new ArrayList<>();
        int index = 1;
        for (JournalLine line : this.lines) {
            reversedLines.add(line.reversedCopy(index++));
        }

        String reversalDesc = "Reversal of " + this.entryNumber + ": "
                + (reason != null ? reason.trim() : "Corrections");

        return new JournalEntry(
                null,
                null,
                this.tenantId,
                newEntryNumber,
                this.entryNumber,
                "REVERSAL",
                EntryType.REVERSING,
                EntryStatus.POSTED,
                now,
                now,
                reversalDesc,
                this.periodId,
                this.id,
                null,
                newIdempotencyKey,
                this.currency,
                reversedLines,
                this.totalAmount,
                this.metadata,
                now,
                actor,
                now);
    }

    private static List<JournalLine> validateAndSortLines(List<JournalLine> rawLines) {
        if (rawLines == null || rawLines.size() < 2) {
            throw new DomainException("JournalEntry must contain at least 2 lines (1 debit and 1 credit)");
        }

        List<JournalLine> copy = new ArrayList<>(rawLines);
        copy.sort(Comparator.comparingInt(JournalLine::lineNumber));

        for (int i = 0; i < copy.size(); i++) {
            if (copy.get(i).lineNumber() != i + 1) {
                throw new DomainException("Line numbers must be consecutive starting from 1");
            }
        }
        return Collections.unmodifiableList(copy);
    }

    private static void validateEntryNumber(String entryNumber) {
        if (entryNumber == null || entryNumber.isBlank()) {
            throw new DomainException("entryNumber is required");
        }
        if (!ENTRY_NUMBER_PATTERN.matcher(entryNumber.trim()).matches()) {
            throw new DomainException("entryNumber contains invalid characters: " + entryNumber);
        }
    }

    private static String validateCurrency(String rawCurrency) {
        if (rawCurrency == null || rawCurrency.isBlank()) {
            throw new DomainException("currency is required");
        }
        String clean = rawCurrency.trim().toUpperCase();
        try {
            Currency.getInstance(clean);
            return clean;
        } catch (IllegalArgumentException e) {
            throw new DomainException("Invalid ISO-4217 currency code: " + rawCurrency);
        }
    }
}