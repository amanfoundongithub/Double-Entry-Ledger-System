package com.ledger_core.ledger_core.v2.reporting.application;

import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountRepositoryV2;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryDocument;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryRepositoryV2;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalLineDocument;
import com.ledger_core.ledger_core.v2.reporting.api.AccountLedgerEntryLine;
import com.ledger_core.ledger_core.v2.reporting.api.AccountLedgerResponse;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Builds account ledger reports from v2 account and journal data.
 *
 * @author amanfoundongithub
 * @version 2.1.5
 */
@Service("accountLedgerServiceV2")
@Transactional(readOnly = true)
public class AccountLedgerService {

    private static final String JOURNAL_ENTRIES_COLLECTION = "journal_entries_v2";

    private final AccountRepositoryV2 accountRepository;
    private final JournalEntryRepositoryV2 journalEntryRepository;
    private final MongoTemplate mongoTemplate;

    /**
     * Creates the ledger service using the v2 repositories and MongoDB template.
     *
     * @param accountRepository The v2 account repository.
     * @param journalEntryRepository The v2 journal repository.
     * @param mongoTemplate The MongoDB template used to aggregate balances.
     */
    public AccountLedgerService(
            AccountRepositoryV2 accountRepository,
            JournalEntryRepositoryV2 journalEntryRepository,
            MongoTemplate mongoTemplate
    ) {
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Retrieves an account ledger and running balances for the requested date
     * range.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param startDate The first included date.
     * @param endDate The last included date.
     * @return The account ledger report.
     * @throws DomainException If the date range is invalid or the account is not
     *         found for the tenant.
     */
    public AccountLedgerResponse getAccountLedger(
            String tenantId,
            String accountId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(accountId, "accountId is required");
        if (endDate.isBefore(startDate)) {
            throw new DomainException("endDate cannot be before startDate");
        }

        Account account = accountRepository.findByIdAndTenantId(accountId, tenantId)
                .orElseThrow(() -> new DomainException("Account not found with id: " + accountId));

        Instant startInstant = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant endInstant = endDate.plusDays(1).atStartOfDay().minusNanos(1).toInstant(ZoneOffset.UTC);

        NormalSide normalSide = account.getNormalSide();
        boolean contra = account.isContra();

        // 1. Efficient DB aggregation for opening balance prior to startInstant
        BigDecimal openingBalance = computeOpeningBalance(tenantId, accountId, startInstant, normalSide, contra);
        NormalSide openingBalanceSide = resolveBalanceSide(openingBalance, normalSide);

        // 2. Fetch in-range documents using index scan {'tenantId': 1, 'lines.accountId': 1, 'postingDate': 1}
        List<JournalEntryDocument> inRangeEntries = journalEntryRepository
                .findByTenantIdAndLinesAccountIdAndStatusAndPostingDateBetweenOrderByPostingDateAsc(
                        tenantId,
                        accountId,
                        EntryStatus.POSTED,
                        startInstant,
                        endInstant
                );

        List<RawLedgerLine> inRangeLines = new ArrayList<>();
        for (JournalEntryDocument doc : inRangeEntries) {
            if (doc.lines() == null) continue;
            for (JournalLineDocument line : doc.lines()) {
                if (accountId.equals(line.accountId())) {
                    inRangeLines.add(new RawLedgerLine(doc, line));
                }
            }
        }

        // Sort by posting date, then creation time, then entry number
        inRangeLines.sort(
                Comparator.comparing((RawLedgerLine r) -> r.entry().postingDate())
                        .thenComparing(r -> r.entry().createdAt(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(r -> r.entry().entryNumber(), Comparator.nullsLast(Comparator.naturalOrder()))
        );

        BigDecimal runningBalance = openingBalance;
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        List<AccountLedgerEntryLine> ledgerEntries = new ArrayList<>(inRangeLines.size());

        for (RawLedgerLine item : inRangeLines) {
            JournalEntryDocument entry = item.entry();
            JournalLineDocument line = item.line();

            BigDecimal debit = line.debitAmount() != null ? line.debitAmount() : BigDecimal.ZERO;
            BigDecimal credit = line.creditAmount() != null ? line.creditAmount() : BigDecimal.ZERO;

            totalDebits = totalDebits.add(debit);
            totalCredits = totalCredits.add(credit);

            BigDecimal delta = signedDelta(debit, credit, normalSide, contra);
            runningBalance = runningBalance.add(delta);
            NormalSide currentSide = resolveBalanceSide(runningBalance, normalSide);

            ledgerEntries.add(new AccountLedgerEntryLine(
                    line.lineNumber(),
                    entry.id(),
                    entry.entryNumber(),
                    entry.reference(),
                    entry.sourceType(),
                    entry.status(),
                    entry.postingDate(),
                    entry.transactionDate(),
                    entry.periodId(),
                    entry.description(),
                    line.memo(),
                    debit,
                    credit,
                    runningBalance.abs(),
                    currentSide,
                    line.metadata() != null ? line.metadata() : Collections.emptyMap()
            ));
        }

        BigDecimal netPeriodChange = totalDebits.subtract(totalCredits);
        NormalSide closingBalanceSide = resolveBalanceSide(runningBalance, normalSide);

        return new AccountLedgerResponse(
                tenantId,
                account.getId(),
                account.getCode(),
                account.getName(),
                account.getType(),
                account.getNormalSide(),
                account.isContra(),
                account.getCurrency(),
                startInstant,
                endInstant,
                openingBalance.abs(),
                openingBalanceSide,
                totalDebits,
                totalCredits,
                netPeriodChange,
                runningBalance.abs(),
                closingBalanceSide,
                ledgerEntries.size(),
                ledgerEntries
        );
    }

    private BigDecimal computeOpeningBalance(
            String tenantId,
            String accountId,
            Instant cutoffExclusive,
            NormalSide normalSide,
            boolean contra
    ) {
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("status").is(EntryStatus.POSTED.name())
                .and("postingDate").lt(cutoffExclusive)
                .and("lines.accountId").is(accountId);

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.unwind("lines"),
                Aggregation.match(Criteria.where("lines.accountId").is(accountId)),
                Aggregation.group()
                        .sum("lines.debitAmount").as("totalDebits")
                        .sum("lines.creditAmount").as("totalCredits")
        );

        AggregationResults<AccountBalanceTotals> results = mongoTemplate.aggregate(
                aggregation,
                JOURNAL_ENTRIES_COLLECTION,
                AccountBalanceTotals.class
        );

        AccountBalanceTotals totals = results.getUniqueMappedResult();
        if (totals == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal debits = totals.debits();
        BigDecimal credits = totals.credits();

        return signedDelta(debits, credits, normalSide, contra);
    }

    private static BigDecimal signedDelta(BigDecimal debit, BigDecimal credit, NormalSide normalSide, boolean contra) {
        boolean debitIncreases = (normalSide == NormalSide.DEBIT);
        if (contra) {
            debitIncreases = !debitIncreases;
        }
        return debitIncreases ? debit.subtract(credit) : credit.subtract(debit);
    }

    private static NormalSide resolveBalanceSide(BigDecimal signedBalance, NormalSide normalSide) {
        if (signedBalance.compareTo(BigDecimal.ZERO) >= 0) {
            return normalSide;
        }
        return normalSide.opposite();
    }

    private record RawLedgerLine(JournalEntryDocument entry, JournalLineDocument line) {}

    private record AccountBalanceTotals(Decimal128 totalDebits, Decimal128 totalCredits) {
        BigDecimal debits() {
            return totalDebits == null ? BigDecimal.ZERO : totalDebits.bigDecimalValue();
        }

        BigDecimal credits() {
            return totalCredits == null ? BigDecimal.ZERO : totalCredits.bigDecimalValue();
        }
    }
}