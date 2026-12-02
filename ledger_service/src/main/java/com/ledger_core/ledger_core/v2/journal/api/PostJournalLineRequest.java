package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Validated API request for one journal entry line.
 *
 * @param accountId        The account identifier, if resolving by identifier.
 * @param accountCode      The account code, if resolving by code.
 * @param debitAmount      The debit amount.
 * @param creditAmount     The credit amount.
 * @param memo             An optional line description.
 * @param cashFlowCategory The optional cash-flow classification override.
 * @param metadata         Additional line metadata.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record PostJournalLineRequest(
        String accountId,

        @Size(max = 32, message = "accountCode must not exceed 32 characters")
        String accountCode,

        @DecimalMin(value = "0.00", message = "debitAmount must be non-negative")
        @Digits(integer = 16, fraction = 4, message = "debitAmount exceeds max precision")
        BigDecimal debitAmount,

        @DecimalMin(value = "0.00", message = "creditAmount must be non-negative")
        @Digits(integer = 16, fraction = 4, message = "creditAmount exceeds max precision")
        BigDecimal creditAmount,

        @Size(max = 255, message = "memo cannot exceed 255 characters")
        String memo,

        CashFlowCategory cashFlowCategory,

        Map<String, String> metadata
) {
    /**
     * Converts this request to an application command.
     *
     * @return The journal line command.
     */
    public PostJournalLineCommand toCommand() {
        return new PostJournalLineCommand(
                accountId,
                accountCode,
                debitAmount,
                creditAmount,
                memo,
                cashFlowCategory,
                metadata
        );
    }
}