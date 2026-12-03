package com.ledger_core.ledger_core.v2.journal.domain;

import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * A validated journal entry line containing its account, posting amounts, and
 * optional cash flow and metadata details.
 *
 * @param lineNumber       The positive, one-based position of the line in its
 *                         entry.
 * @param accountId        The identifier of the account receiving the posting.
 * @param accountCode      The code of the account receiving the posting.
 * @param accountName      The name of the account receiving the posting.
 * @param accountType      The type of the account receiving the posting.
 * @param debitAmount      The debit amount, or zero when absent.
 * @param creditAmount     The credit amount, or zero when absent.
 * @param memo             An optional line description.
 * @param cashFlowCategory The cash flow classification, defaulting to
 *                         {@link CashFlowCategory#NONE}.
 * @param metadata         Additional line metadata.
 * @author amanfoundongithub
 * @version 2.1.1
 */
public record JournalLine(
        int lineNumber,
        String accountId,
        String accountCode,
        String accountName,
        AccountType accountType,
        MonetaryAmount debitAmount,
        MonetaryAmount creditAmount,
        String memo,
        CashFlowCategory cashFlowCategory,
        Map<String, String> metadata) {
    /**
     * Validates the line and normalizes optional amounts, cash flow category,
     * and metadata.
     *
     * @throws DomainException      If the line number is invalid or both/neither
     *                              posting amounts are positive.
     * @throws NullPointerException If a required account field is null.
     */
    public JournalLine {
        if (lineNumber < 1) {
            throw new DomainException("lineNumber must be positive and 1-based");
        }
        Objects.requireNonNull(accountId, "accountId is required");
        Objects.requireNonNull(accountCode, "accountCode is required");
        Objects.requireNonNull(accountName, "accountName is required");
        Objects.requireNonNull(accountType, "accountType is required");

        debitAmount = debitAmount != null ? debitAmount : MonetaryAmount.ZERO;
        creditAmount = creditAmount != null ? creditAmount : MonetaryAmount.ZERO;
        cashFlowCategory = cashFlowCategory != null ? cashFlowCategory : CashFlowCategory.NONE;
        metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();

        if (debitAmount.isNegative() || creditAmount.isNegative()) {
            throw new DomainException("JournalLine debit and credit amounts must be non-negative");
        }

        boolean hasDebit = debitAmount.isPositive();
        boolean hasCredit = creditAmount.isPositive();

        if (hasDebit && hasCredit) {
            throw new DomainException("JournalLine cannot have both debitAmount > 0 and creditAmount > 0");
        }
        if (!hasDebit && !hasCredit) {
            throw new DomainException("JournalLine must have either a positive debitAmount or a positive creditAmount");
        }
    }

    /**
     * Determines whether this line posts a debit.
     *
     * @return True when the debit amount is positive.
     */
    public boolean isDebit() {
        return debitAmount.isPositive();
    }

    /**
     * Returns the non-zero amount posted on this line.
     *
     * @return The debit amount for a debit line, or the credit amount otherwise.
     */
    public MonetaryAmount netAmount() {
        return isDebit() ? debitAmount : creditAmount;
    }

    /**
     * Creates a mirrored line with debit and credit amounts swapped.
     *
     * @param newLineNumber The line number to assign to the reversed copy.
     * @return A copy with swapped amounts and a reversal memo.
     */
    public JournalLine reversedCopy(int newLineNumber) {
        String reversedMemo = (memo != null && !memo.isBlank())
                ? "Reversal: " + memo
                : "Reversal";

        return new JournalLine(
                newLineNumber,
                accountId,
                accountCode,
                accountName,
                accountType,
                creditAmount,
                debitAmount,
                reversedMemo,
                cashFlowCategory,
                metadata);
    }
}