package com.ledger_core.ledger_core.v2.journal.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated API request for reversing a journal entry.
 *
 * @param reason   The reason for the reversal.
 * @param periodId The reversal accounting period.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record ReverseJournalEntryRequest(
        @NotBlank(message = "Audit reason is required for reversals")
        @Size(max = 255, message = "Reason cannot exceed 255 characters")
        String reason,

        @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "periodId must follow 'YYYY-MM' format")
        String periodId
) {
    /**
     * Converts this request to an application command.
     *
     * @param tenantId The owning tenant.
     * @param targetEntryId The identifier of the entry to reverse.
     * @param idempotencyKey The key used to prevent duplicate reversal.
     * @param actor The actor creating the reversal.
     * @return The reversal command.
     */
    public ReverseJournalEntryCommand toCommand(String tenantId, String targetEntryId, String idempotencyKey, String actor) {
        return new ReverseJournalEntryCommand(
                tenantId,
                targetEntryId,
                periodId,
                idempotencyKey,
                reason,
                actor
        );
    }
}