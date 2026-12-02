package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Validated API request for posting a journal entry.
 *
 * @param reference       An optional external reference.
 * @param sourceType      The entry source.
 * @param entryType       The entry purpose.
 * @param postingDate     The posting timestamp.
 * @param transactionDate The transaction timestamp.
 * @param description     The entry description.
 * @param periodId        The accounting period code.
 * @param currency        The ISO-4217 currency code.
 * @param lines           The debit and credit lines.
 * @param metadata        Additional entry metadata.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record PostJournalEntryRequest(
        @Size(max = 64, message = "reference must not exceed 64 characters")
        String reference,

        @Size(max = 32, message = "sourceType must not exceed 32 characters")
        String sourceType,

        EntryType entryType,

        Instant postingDate,

        Instant transactionDate,

        @NotBlank(message = "description is required")
        @Size(max = 500, message = "description cannot exceed 500 characters")
        String description,

        @Pattern(
                regexp = "^[A-Za-z0-9._\\-]{1,32}$",
                message = "periodId must be 1-32 alphanumeric characters, '.', '_', or '-'"
        )
        String periodId,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a valid 3-letter ISO-4217 code")
        String currency,

        @NotEmpty(message = "lines cannot be empty")
        @Size(min = 2, message = "Journal entry must contain at least 2 lines (1 debit and 1 credit)")
        List<@Valid PostJournalLineRequest> lines,

        Map<String, String> metadata
) {
    /**
     * Converts this request to an application command.
     *
     * @param tenantId The owning tenant.
     * @param idempotencyKey The key used to prevent duplicate posting.
     * @param actor The actor creating the entry.
     * @return The posting command.
     */
    public PostJournalEntryCommand toCommand(String tenantId, String idempotencyKey, String actor) {
        return new PostJournalEntryCommand(
                tenantId,
                reference,
                sourceType,
                entryType,
                postingDate,
                transactionDate,
                description,
                periodId,
                idempotencyKey,
                currency,
                lines.stream().map(PostJournalLineRequest::toCommand).toList(),
                metadata,
                actor
        );
    }
}