package com.ledger_core.ledger_core.v2.journal.domain;

import com.ledger_core.ledger_core.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.shared.exceptions.ImbalancedEntryException;
import com.ledger_core.ledger_core.shared.money.MonetaryAmount;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A tenant-owned journal entry containing balanced debit and credit lines,
 * lifecycle status, posting details, and reversal information.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
@Document(collection = "journal_entries_v2")
@CompoundIndexes({
        // Enforces uniqueness of business entry number per organization
        @CompoundIndex(name = "idx_tenant_entry_number", def = "{'tenantId': 1, 'entryNumber': 1}", unique = true),
        // Guarantees zero duplicate postings across external integrations
        @CompoundIndex(name = "idx_tenant_idempotency", def = "{'tenantId': 1, 'idempotencyKey': 1}", unique = true),
        // Fast time-series querying by period and posting date
        @CompoundIndex(name = "idx_tenant_period_posting", def = "{'tenantId': 1, 'periodId': 1, 'postingDate': -1}"),
        // Fast subledger indexing by status and date
        @CompoundIndex(name = "idx_tenant_status_posting", def = "{'tenantId': 1, 'status': 1, 'postingDate': -1}")
})
public class JournalEntry {

    @Id
    private String id;

    @Version
    private Long version;

    private String tenantId;
    private String entryNumber;
    private String reference;
    private String sourceType;
    private EntryType entryType;
    private EntryStatus status;

    private Instant postingDate;
    private Instant transactionDate;
    private String description;
    private String periodId;

    private String reversalOfEntryId;
    private String reversedByEntryId;
    private String idempotencyKey;

    private String currency;
    private List<JournalLine> lines;
    private MonetaryAmount totalAmount;

    private Map<String, String> metadata;

    @CreatedDate
    private Instant createdAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedDate
    private Instant updatedAt;

    protected JournalEntry() {
    }

    /**
     * Creates a journal entry and validates its required fields, lines, and balance.
     *
     * @param id The persisted entry identifier.
     * @param tenantId The owning tenant.
     * @param entryNumber The tenant-unique business entry number.
     * @param reference An optional external or descriptive reference.
     * @param sourceType The source of the entry, defaulting to {@code MANUAL}.
     * @param entryType The entry purpose, defaulting to {@link EntryType#STANDARD}.
     * @param status The lifecycle status.
     * @param postingDate The date the entry posts to the ledger.
     * @param transactionDate The date of the underlying transaction.
     * @param description The entry description.
     * @param periodId The accounting period identifier.
     * @param reversalOfEntryId The identifier of the entry this reverses, if any.
     * @param reversedByEntryId The identifier of the reversing entry, if any.
     * @param idempotencyKey The key used to prevent duplicate posting.
     * @param currency The ISO-4217 currency code.
     * @param lines The debit and credit lines.
     * @param metadata Additional entry metadata.
     * @param createdAt The entry creation timestamp.
     * @param createdBy The actor who created the entry.
     * @param updatedAt The last update timestamp.
     * @throws DomainException If the lines are invalid or their numbers are not consecutive.
     * @throws ImbalancedEntryException If total debits and credits differ.
     */
    public JournalEntry(
            String id,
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
            Map<String, String> metadata,
            Instant createdAt,
            String createdBy,
            Instant updatedAt
    ) {
        this.id = id;
        this.tenantId = requireNonBlank(tenantId, "tenantId");
        this.entryNumber = requireNonBlank(entryNumber, "entryNumber");
        this.reference = reference;
        this.sourceType = sourceType != null ? sourceType.trim().toUpperCase() : "MANUAL";
        this.entryType = entryType != null ? entryType : EntryType.STANDARD;
        this.status = Objects.requireNonNull(status, "status is required");
        this.postingDate = Objects.requireNonNull(postingDate, "postingDate is required");
        this.transactionDate = Objects.requireNonNull(transactionDate, "transactionDate is required");
        this.description = requireNonBlank(description, "description");
        this.periodId = requireNonBlank(periodId, "periodId");
        this.reversalOfEntryId = reversalOfEntryId;
        this.reversedByEntryId = reversedByEntryId;
        this.idempotencyKey = requireNonBlank(idempotencyKey, "idempotencyKey");
        this.currency = validateCurrency(currency);
        this.metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.createdBy = requireNonBlank(createdBy, "createdBy");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");

        // Validate Lines & Balancing Invariant
        this.lines = validateAndSortLines(lines);

        MonetaryAmount computedDebits = totalDebits(this.lines);
        MonetaryAmount computedCredits = totalCredits(this.lines);

        if (computedDebits.compareTo(computedCredits) != 0) {
            throw new ImbalancedEntryException(computedDebits.value(), computedCredits.value());
        }

        this.totalAmount = computedDebits;
    }

    // --- Factory Methods ---

    /**
     * Creates a posted journal entry using the supplied transaction details.
     *
     * @param tenantId The owning tenant.
     * @param entryNumber The tenant-unique business entry number.
     * @param reference An optional external or descriptive reference.
     * @param sourceType The source of the entry.
     * @param entryType The entry purpose.
     * @param postingDate The date the entry posts to the ledger.
     * @param transactionDate The date of the underlying transaction.
     * @param description The entry description.
     * @param periodId The accounting period identifier.
     * @param idempotencyKey The key used to prevent duplicate posting.
     * @param currency The ISO-4217 currency code.
     * @param lines The debit and credit lines.
     * @param metadata Additional entry metadata.
     * @param actor The actor creating the entry.
     * @param now The creation and update timestamp.
     * @return The newly created posted entry.
     */
    public static JournalEntry createPosted(
            String tenantId,
            String entryNumber,
            String reference,
            String sourceType,
            EntryType entryType,
            Instant postingDate,
            Instant transactionDate,
            String description,
            String periodId,
            String idempotencyKey,
            String currency,
            List<JournalLine> lines,
            Map<String, String> metadata,
            String actor,
            Instant now
    ) {
        return new JournalEntry(
                null,
                tenantId,
                entryNumber,
                reference,
                sourceType,
                entryType,
                EntryStatus.POSTED,
                postingDate,
                transactionDate,
                description,
                periodId,
                null,
                null,
                idempotencyKey,
                currency,
                lines,
                metadata,
                now,
                actor,
                now
        );
    }

    // --- Domain Behaviors ---

    /**
     * Marks this entry as reversed and links it to the reversing entry.
     *
     * @param reversingEntryId The identifier of the reversing entry.
     * @param now The time the entry is marked reversed.
     * @throws DomainException If this entry is not posted or has already been reversed.
     */
    public void markReversed(String reversingEntryId, Instant now) {
        requireNonBlank(reversingEntryId, "reversingEntryId");
        if (this.status != EntryStatus.POSTED) {
            throw new DomainException("Only POSTED entries can be reversed. Current status: " + this.status);
        }
        if (this.reversedByEntryId != null) {
            throw new DomainException("JournalEntry '" + this.entryNumber + "' is already reversed by: " + this.reversedByEntryId);
        }
        this.status = EntryStatus.REVERSED;
        this.reversedByEntryId = reversingEntryId;
        this.updatedAt = Objects.requireNonNull(now, "now is required");
    }

    /**
     * Creates a balanced reversal entry and marks this entry as reversed.
     *
     * @param newEntryNumber The business entry number for the reversal.
     * @param newIdempotencyKey The idempotency key for the reversal.
     * @param reason The reason for the reversal.
     * @param actor The actor creating the reversal.
     * @param now The reversal timestamp.
     * @return The newly created posted reversal entry.
     * @throws DomainException If this entry is not posted.
     */
    public JournalEntry createReversalEntry(
            String newEntryNumber,
            String newIdempotencyKey,
            String reason,
            String actor,
            Instant now
    ) {
        if (this.status != EntryStatus.POSTED) {
            throw new DomainException("Cannot reverse entry with status: " + this.status);
        }

        List<JournalLine> reversedLines = new ArrayList<>();
        int index = 1;
        for (JournalLine line : this.lines) {
            reversedLines.add(line.reversedCopy(index++));
        }

        String reversalDesc = "Reversal of " + this.entryNumber + ": " + (reason != null ? reason.trim() : "Correcting Entry");

        JournalEntry reversal = new JournalEntry(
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
                this.metadata,
                now,
                actor,
                now
        );

        this.markReversed(reversal.getId() != null ? reversal.getId() : newEntryNumber, now);
        return reversal;
    }

    // --- Static Calculation Utilities ---

    /**
     * Calculates the sum of debit amounts across journal lines.
     *
     * @param lines The lines to total.
     * @return The total debit amount, or zero when no debit amounts are present.
     */
    public static MonetaryAmount totalDebits(List<JournalLine> lines) {
        return lines.stream()
                .map(JournalLine::debitAmount)
                .reduce(MonetaryAmount.ZERO, MonetaryAmount::add);
    }

    /**
     * Calculates the sum of credit amounts across journal lines.
     *
     * @param lines The lines to total.
     * @return The total credit amount, or zero when no credit amounts are present.
     */
    public static MonetaryAmount totalCredits(List<JournalLine> lines) {
        return lines.stream()
                .map(JournalLine::creditAmount)
                .reduce(MonetaryAmount.ZERO, MonetaryAmount::add);
    }

    // --- Validation Guards ---

    private static List<JournalLine> validateAndSortLines(List<JournalLine> rawLines) {
        if (rawLines == null || rawLines.size() < 2) {
            throw new DomainException("JournalEntry must contain at least 2 lines (debit and credit)");
        }

        List<JournalLine> copy = new ArrayList<>(rawLines);
        copy.sort(Comparator.comparingInt(JournalLine::lineNumber));

        // Enforce consecutive line numbering: 1, 2, 3...
        for (int i = 0; i < copy.size(); i++) {
            if (copy.get(i).lineNumber() != i + 1) {
                throw new DomainException("Line numbers must be consecutive starting from 1");
            }
        }

        return Collections.unmodifiableList(copy);
    }

    private static String validateCurrency(String rawCurrency) {
        String code = requireNonBlank(rawCurrency, "currency").toUpperCase();
        try {
            Currency.getInstance(code);
            return code;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid ISO-4217 currency code: " + rawCurrency);
        }
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    // --- Getters ---

    public String getId() { return id; }
    public Long getVersion() { return version; }
    public String getTenantId() { return tenantId; }
    public String getEntryNumber() { return entryNumber; }
    public String getReference() { return reference; }
    public String getSourceType() { return sourceType; }
    public EntryType getEntryType() { return entryType; }
    public EntryStatus getStatus() { return status; }
    public Instant getPostingDate() { return postingDate; }
    public Instant getTransactionDate() { return transactionDate; }
    public String getDescription() { return description; }
    public String getPeriodId() { return periodId; }
    public String getReversalOfEntryId() { return reversalOfEntryId; }
    public String getReversedByEntryId() { return reversedByEntryId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getCurrency() { return currency; }
    public List<JournalLine> getLines() { return lines; }
    public MonetaryAmount getTotalAmount() { return totalAmount; }
    public Map<String, String> getMetadata() { return metadata; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof JournalEntry that)) return false;
        if (this.id != null && that.id != null) {
            return Objects.equals(this.id, that.id);
        }
        return Objects.equals(this.tenantId, that.tenantId) && Objects.equals(this.entryNumber, that.entryNumber);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(tenantId, entryNumber);
    }
}