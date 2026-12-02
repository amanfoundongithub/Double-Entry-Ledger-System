package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Request data for one debit or credit line in a journal entry.
 *
 * @param accountId        The account identifier, if resolving by identifier.
 * @param accountCode      The account code, if resolving by code.
 * @param debitAmount      The debit amount, if this is a debit line.
 * @param creditAmount     The credit amount, if this is a credit line.
 * @param memo             An optional line description.
 * @param cashFlowCategory The optional cash-flow classification override.
 * @param metadata         Additional line metadata.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record PostJournalLineCommand(
        String accountId,
        String accountCode,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        String memo,
        CashFlowCategory cashFlowCategory,
        Map<String, String> metadata
) {
}