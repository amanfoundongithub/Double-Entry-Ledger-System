package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * A posted journal line as presented in an account ledger report.
 *
 * @param lineNumber The one-based line number within the entry.
 * @param journalEntryId The journal entry identifier.
 * @param entryNumber The business entry number.
 * @param reference The external reference.
 * @param sourceType The source of the entry.
 * @param status The journal entry status.
 * @param postingDate The date the entry posts to the ledger.
 * @param transactionDate The date of the underlying transaction.
 * @param periodId The accounting period identifier.
 * @param description The journal entry description.
 * @param memo The journal line memo.
 * @param debitAmount The debit amount.
 * @param creditAmount The credit amount.
 * @param runningBalance The balance after this line.
 * @param runningBalanceSide The side of the running balance.
 * @param metadata Additional line metadata.
 * @author amanfoundongithub
 * @version 2.1.3
 */
public record AccountLedgerEntryLine(
        int lineNumber,
        String journalEntryId,
        String entryNumber,
        String reference,
        String sourceType,
        EntryStatus status,
        Instant postingDate,
        Instant transactionDate,
        String periodId,
        String description,
        String memo,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        BigDecimal runningBalance,
        NormalSide runningBalanceSide,
        Map<String, String> metadata
) {
    /**
     * Validates required entry details and normalizes nullable amounts and
     * metadata.
     */
    public AccountLedgerEntryLine {
        Objects.requireNonNull(journalEntryId, "journalEntryId is required");
        Objects.requireNonNull(entryNumber, "entryNumber is required");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(postingDate, "postingDate is required");

        debitAmount = debitAmount != null ? debitAmount : BigDecimal.ZERO;
        creditAmount = creditAmount != null ? creditAmount : BigDecimal.ZERO;
        runningBalance = runningBalance != null ? runningBalance : BigDecimal.ZERO;
        metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();
    }
}