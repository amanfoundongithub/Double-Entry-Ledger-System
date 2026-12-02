package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.journal.domain.JournalLine;

import java.math.BigDecimal;

/**
 * API representation of a journal line.
 *
 * @param accountId        The account identifier.
 * @param accountCode      The account code.
 * @param accountName      The account display name.
 * @param accountType      The account category.
 * @param debitAmount      The debit amount.
 * @param creditAmount     The credit amount.
 * @param memo             The line description.
 * @param cashFlowCategory The cash-flow classification.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalLineResponse(
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        String memo,
        CashFlowCategory cashFlowCategory
) {
    /**
     * Maps a journal domain line to its API representation.
     *
     * @param line The domain line.
     * @return The corresponding response.
     */
    public static JournalLineResponse fromDomain(JournalLine line) {
        return new JournalLineResponse(
                line.accountId(),
                line.accountCode(),
                line.accountName(),
                line.accountType(),
                line.debitAmount().value(),
                line.creditAmount().value(),
                line.memo(),
                line.cashFlowCategory()
        );
    }
}
