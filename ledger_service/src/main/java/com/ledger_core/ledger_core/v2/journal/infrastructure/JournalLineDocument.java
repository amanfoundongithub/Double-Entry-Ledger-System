package com.ledger_core.ledger_core.v2.journal.infrastructure;

import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.journal.domain.JournalLine;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;

/**
 * MongoDB persistence representation of a journal line.
 *
 * @param lineNumber       The one-based position of the line in its entry.
 * @param accountId        The identifier of the account receiving the posting.
 * @param accountCode      The code of the account receiving the posting.
 * @param accountName      The name of the account receiving the posting.
 * @param accountType      The type of the account receiving the posting.
 * @param debitAmount      The persisted debit amount.
 * @param creditAmount     The persisted credit amount.
 * @param memo             The optional line description.
 * @param cashFlowCategory The cash flow classification.
 * @param metadata         Additional line metadata.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalLineDocument(
        int lineNumber,
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        String memo,
        CashFlowCategory cashFlowCategory,
        Map<String, String> metadata) {
    /**
     * Converts a domain journal line into its persistence representation.
     *
     * @param line The domain line to convert.
     * @return The corresponding persistence document.
     */
    public static JournalLineDocument fromDomain(JournalLine line) {
        return new JournalLineDocument(
                line.lineNumber(),
                line.accountId(),
                line.accountCode(),
                line.accountName(),
                line.accountType(),
                line.debitAmount().value(),
                line.creditAmount().value(),
                line.memo(),
                line.cashFlowCategory(),
                line.metadata() != null ? Map.copyOf(line.metadata()) : Collections.emptyMap());
    }

    /**
     * Converts this persistence representation into a domain journal line.
     *
     * @return The corresponding domain line.
     */
    public JournalLine toDomain() {
        return new JournalLine(
                lineNumber,
                accountId,
                accountCode,
                accountName,
                accountType,
                MonetaryAmount.of(debitAmount),
                MonetaryAmount.of(creditAmount),
                memo,
                cashFlowCategory,
                metadata != null ? Map.copyOf(metadata) : Collections.emptyMap());
    }
}