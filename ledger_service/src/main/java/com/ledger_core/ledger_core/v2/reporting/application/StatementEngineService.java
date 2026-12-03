package com.ledger_core.ledger_core.v2.reporting.application;

import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountRepositoryV2;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.reporting.api.BalanceSheetResponse;
import com.ledger_core.ledger_core.v2.reporting.api.CashFlowLine;
import com.ledger_core.ledger_core.v2.reporting.api.CashFlowStatementResponse;
import com.ledger_core.ledger_core.v2.reporting.api.IncomeStatementResponse;
import com.ledger_core.ledger_core.v2.reporting.api.StatementLine;
import com.ledger_core.ledger_core.v2.reporting.api.TrialBalanceResponse;
import com.ledger_core.ledger_core.v2.reporting.api.TrialBalanceRow;
import org.bson.types.Decimal128;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds v2 financial statements from tenant-scoped accounts and posted journal
 * entries.
 *
 * @author amanfoundongithub
 * @version 2.1.5
 */
@Service("statementEngineServiceV2")
@Transactional(readOnly = true)
public class StatementEngineService {

    private static final String JOURNAL_ENTRIES_COLLECTION = "journal_entries_v2";

    private final MongoTemplate mongoTemplate;
    private final AccountRepositoryV2 accountRepository;

    /**
     * Creates the statement engine with its MongoDB and account dependencies.
     *
     * @param mongoTemplate The MongoDB template used for journal aggregations.
     * @param accountRepository The v2 account repository.
     */
    public StatementEngineService(MongoTemplate mongoTemplate, AccountRepositoryV2 accountRepository) {
        this.mongoTemplate = mongoTemplate;
        this.accountRepository = accountRepository;
    }

    /**
     * Calculates account debit and credit balances as of a date.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency, defaulting to INR when omitted.
     * @param asOfDate The cutoff timestamp.
     * @param periodId The period identifier to include in the response.
     * @return The trial balance report.
     */
    public TrialBalanceResponse getTrialBalance(String tenantId, String currency, Instant asOfDate, String periodId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(asOfDate, "asOfDate is required");
        String reportingCurrency = currency != null ? currency.trim().toUpperCase() : "INR";

        List<AccountActivity> activities = aggregateActivity(tenantId, null, asOfDate);

        BigDecimal sumDebits = BigDecimal.ZERO;
        BigDecimal sumCredits = BigDecimal.ZERO;

        List<TrialBalanceRow> rows = new ArrayList<>();
        for (AccountActivity act : activities) {
            BigDecimal debits = act.debits().value();
            BigDecimal credits = act.credits().value();

            BigDecimal netDebit = BigDecimal.ZERO;
            BigDecimal netCredit = BigDecimal.ZERO;

            if (debits.compareTo(credits) >= 0) {
                netDebit = debits.subtract(credits);
            } else {
                netCredit = credits.subtract(debits);
            }

            sumDebits = sumDebits.add(netDebit);
            sumCredits = sumCredits.add(netCredit);

            rows.add(new TrialBalanceRow(
                    act.account().getId(),
                    act.account().getCode(),
                    act.account().getName(),
                    act.account().getType(),
                    act.account().getNormalSide(),
                    act.account().isContra(),
                    BigDecimal.ZERO,
                    debits,
                    credits,
                    netDebit,
                    netCredit
            ));
        }

        return new TrialBalanceResponse(
                tenantId,
                reportingCurrency,
                asOfDate,
                periodId,
                rows,
                sumDebits,
                sumCredits,
                sumDebits.subtract(sumCredits).abs(),
                sumDebits.compareTo(sumCredits) == 0
        );
    }

    /**
     * Calculates revenue, expense, and net income for a date range.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency, defaulting to INR when omitted.
     * @param startDate The start timestamp.
     * @param endDate The end timestamp.
     * @return The income statement report.
     */
    public IncomeStatementResponse getIncomeStatement(String tenantId, String currency, Instant startDate, Instant endDate) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");
        String reportingCurrency = currency != null ? currency.trim().toUpperCase() : "INR";

        List<AccountActivity> activities = aggregateActivity(tenantId, startDate, endDate);

        List<StatementLine> revenues = new ArrayList<>();
        List<StatementLine> expenses = new ArrayList<>();

        MonetaryAmount totalRevenue = MonetaryAmount.ZERO;
        MonetaryAmount totalExpenses = MonetaryAmount.ZERO;

        for (AccountActivity act : activities) {
            Account account = act.account();
            if (account.getType() == AccountType.REVENUE) {
                MonetaryAmount amt = act.statementAmount();
                revenues.add(toStatementLine(account, amt));
                totalRevenue = totalRevenue.add(amt);
            } else if (account.getType() == AccountType.EXPENSE) {
                MonetaryAmount amt = act.statementAmount();
                expenses.add(toStatementLine(account, amt));
                totalExpenses = totalExpenses.add(amt);
            }
        }

        MonetaryAmount netIncome = totalRevenue.subtract(totalExpenses);

        return new IncomeStatementResponse(
                tenantId,
                reportingCurrency,
                startDate,
                endDate,
                revenues,
                Collections.emptyList(),
                totalRevenue.value(),
                expenses,
                netIncome.value(),
                Collections.emptyList(),
                totalRevenue.value(),
                totalExpenses.value(),
                netIncome.value()
        );
    }

    /**
     * Calculates asset, liability, and equity balances as of a date.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency, defaulting to INR when omitted.
     * @param asOfDate The cutoff timestamp.
     * @return The balance sheet report.
     */
    public BalanceSheetResponse getBalanceSheet(String tenantId, String currency, Instant asOfDate) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(asOfDate, "asOfDate is required");
        String reportingCurrency = currency != null ? currency.trim().toUpperCase() : "INR";

        List<AccountActivity> allTimeActivities = aggregateActivity(tenantId, null, asOfDate);

        List<StatementLine> assets = new ArrayList<>();
        List<StatementLine> liabilities = new ArrayList<>();
        List<StatementLine> equity = new ArrayList<>();

        MonetaryAmount totalAssets = MonetaryAmount.ZERO;
        MonetaryAmount totalLiabilities = MonetaryAmount.ZERO;
        MonetaryAmount totalContributedEquity = MonetaryAmount.ZERO;

        MonetaryAmount cumulativeRevenue = MonetaryAmount.ZERO;
        MonetaryAmount cumulativeExpense = MonetaryAmount.ZERO;

        for (AccountActivity act : allTimeActivities) {
            Account account = act.account();
            AccountType type = account.getType();

            switch (type) {
                case ASSET -> {
                    MonetaryAmount amt = act.statementAmount();
                    assets.add(toStatementLine(account, amt));
                    totalAssets = totalAssets.add(amt);
                }
                case LIABILITY -> {
                    MonetaryAmount amt = act.statementAmount();
                    liabilities.add(toStatementLine(account, amt));
                    totalLiabilities = totalLiabilities.add(amt);
                }
                case EQUITY -> {
                    MonetaryAmount amt = act.statementAmount();
                    equity.add(toStatementLine(account, amt));
                    totalContributedEquity = totalContributedEquity.add(amt);
                }
                case REVENUE -> cumulativeRevenue = cumulativeRevenue.add(act.statementAmount());
                case EXPENSE -> cumulativeExpense = cumulativeExpense.add(act.statementAmount());
            }
        }

        MonetaryAmount unclosedNetIncome = cumulativeRevenue.subtract(cumulativeExpense);
        MonetaryAmount totalEquityWithIncome = totalContributedEquity.add(unclosedNetIncome);
        MonetaryAmount totalLiabilitiesAndEquity = totalLiabilities.add(totalEquityWithIncome);

        BigDecimal diff = totalAssets.value().subtract(totalLiabilitiesAndEquity.value()).abs();
        boolean balanced = diff.compareTo(BigDecimal.ZERO) == 0;

        return new BalanceSheetResponse(
                tenantId,
                reportingCurrency,
                asOfDate,
                assets,
                liabilities,
                equity,
                totalAssets.value(),
                totalLiabilities.value(),
                totalContributedEquity.value(),
                unclosedNetIncome.value(),
                totalEquityWithIncome.value(),
                totalLiabilitiesAndEquity.value(),
                diff,
                balanced
        );
    }

    /**
     * Calculates cash flows and reconciles the calculated ending cash balance
     * with posted cash-account activity.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency, defaulting to INR when omitted.
     * @param startDate The start timestamp.
     * @param endDate The end timestamp.
     * @return The cash-flow statement report.
     */
    public CashFlowStatementResponse getCashFlowStatement(String tenantId, String currency, Instant startDate, Instant endDate) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");
        String reportingCurrency = currency != null ? currency.trim().toUpperCase() : "INR";

        Map<String, Account> accountsById = accountRepository.findByTenantIdAndActiveTrueOrderByCodeAsc(tenantId).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));

        Set<String> cashAccountIds = accountsById.values().stream()
                .filter(Account::isCashEquivalent)
                .map(Account::getId)
                .collect(Collectors.toSet());

        MonetaryAmount beginningCash = computeCashBalanceBefore(tenantId, startDate, cashAccountIds);

        Criteria periodCriteria = Criteria.where("tenantId").is(tenantId)
                .and("status").is(EntryStatus.POSTED.name())
                .and("postingDate").gte(startDate).lte(endDate);

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(periodCriteria),
                Aggregation.unwind("lines"),
                Aggregation.match(Criteria.where("lines.accountId").in(cashAccountIds)),
                Aggregation.group("lines.accountId", "lines.cashFlowCategory")
                        .sum("lines.debitAmount").as("totalDebits")
                        .sum("lines.creditAmount").as("totalCredits")
        );

        AggregationResults<RawCashFlowTotals> results = mongoTemplate.aggregate(
                aggregation,
                JOURNAL_ENTRIES_COLLECTION,
                RawCashFlowTotals.class
        );

        List<CashFlowLine> operatingLines = new ArrayList<>();
        List<CashFlowLine> investingLines = new ArrayList<>();
        List<CashFlowLine> financingLines = new ArrayList<>();

        MonetaryAmount operatingTotal = MonetaryAmount.ZERO;
        MonetaryAmount investingTotal = MonetaryAmount.ZERO;
        MonetaryAmount financingTotal = MonetaryAmount.ZERO;

        for (RawCashFlowTotals raw : results.getMappedResults()) {
            Account cashAccount = accountsById.get(raw.accountId());
            if (cashAccount == null) continue;

            MonetaryAmount netCash = raw.debits().subtract(raw.credits());
            CashFlowCategory category = raw.category() != null ? raw.category() : cashAccount.getCashFlowCategory();

            CashFlowLine line = new CashFlowLine(
                    cashAccount.getId(),
                    cashAccount.getCode(),
                    cashAccount.getName(),
                    category,
                    raw.debits().value(),
                    raw.credits().value(),
                    netCash.value()
            );

            switch (category) {
                case OPERATING -> {
                    operatingLines.add(line);
                    operatingTotal = operatingTotal.add(netCash);
                }
                case INVESTING -> {
                    investingLines.add(line);
                    investingTotal = investingTotal.add(netCash);
                }
                case FINANCING -> {
                    financingLines.add(line);
                    financingTotal = financingTotal.add(netCash);
                }
                case NONE -> {
                    // Non-classified cash movements default to operating working capital
                    operatingLines.add(line);
                    operatingTotal = operatingTotal.add(netCash);
                }
            }
        }

        operatingLines.sort(Comparator.comparing(CashFlowLine::accountCode));
        investingLines.sort(Comparator.comparing(CashFlowLine::accountCode));
        financingLines.sort(Comparator.comparing(CashFlowLine::accountCode));

        MonetaryAmount netCashChange = operatingTotal.add(investingTotal).add(financingTotal);
        MonetaryAmount endingCashCalculated = beginningCash.add(netCashChange);
        MonetaryAmount actualEndingCash = computeCashBalanceUpTo(tenantId, endDate, cashAccountIds);

        BigDecimal reconciliationVariance = endingCashCalculated.value().subtract(actualEndingCash.value()).abs();
        boolean reconciled = reconciliationVariance.compareTo(BigDecimal.ZERO) == 0;

        return new CashFlowStatementResponse(
                tenantId,
                reportingCurrency,
                startDate,
                endDate,
                operatingLines,
                investingLines,
                financingLines,
                operatingTotal.value(),
                investingTotal.value(),
                financingTotal.value(),
                netCashChange.value(),
                beginningCash.value(),
                endingCashCalculated.value(),
                actualEndingCash.value(),
                reconciliationVariance,
                reconciled
        );
    }

    private List<AccountActivity> aggregateActivity(String tenantId, Instant startDate, Instant endDate) {
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("status").is(EntryStatus.POSTED.name());

        if (startDate != null && endDate != null) {
            criteria = criteria.and("postingDate").gte(startDate).lte(endDate);
        } else if (startDate != null) {
            criteria = criteria.and("postingDate").gte(startDate);
        } else if (endDate != null) {
            criteria = criteria.and("postingDate").lte(endDate);
        }

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.unwind("lines"),
                Aggregation.group("lines.accountId")
                        .sum("lines.debitAmount").as("totalDebits")
                        .sum("lines.creditAmount").as("totalCredits")
        );

        AggregationResults<RawAccountTotals> results = mongoTemplate.aggregate(
                aggregation,
                JOURNAL_ENTRIES_COLLECTION,
                RawAccountTotals.class
        );

        Map<String, RawAccountTotals> totalsByAccountId = results.getMappedResults().stream()
                .collect(Collectors.toMap(RawAccountTotals::_id, Function.identity()));

        Map<String, Account> accountsById = accountRepository.findByTenantIdAndActiveTrueOrderByCodeAsc(tenantId).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));

        List<AccountActivity> list = new ArrayList<>();
        for (Map.Entry<String, RawAccountTotals> entry : totalsByAccountId.entrySet()) {
            Account account = accountsById.get(entry.getKey());
            if (account != null) {
                list.add(new AccountActivity(
                        account,
                        entry.getValue().debits(),
                        entry.getValue().credits()
                ));
            }
        }

        list.sort(Comparator.comparing(a -> a.account().getCode()));
        return list;
    }

    private MonetaryAmount computeCashBalanceBefore(String tenantId, Instant cutoffExclusive, Set<String> cashAccountIds) {
        if (cashAccountIds.isEmpty()) return MonetaryAmount.ZERO;
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("status").is(EntryStatus.POSTED.name())
                .and("postingDate").lt(cutoffExclusive);
        return sumCashNetMovement(criteria, cashAccountIds);
    }

    private MonetaryAmount computeCashBalanceUpTo(String tenantId, Instant cutoffInclusive, Set<String> cashAccountIds) {
        if (cashAccountIds.isEmpty()) return MonetaryAmount.ZERO;
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
                .and("status").is(EntryStatus.POSTED.name())
                .and("postingDate").lte(cutoffInclusive);
        return sumCashNetMovement(criteria, cashAccountIds);
    }

    private MonetaryAmount sumCashNetMovement(Criteria entryCriteria, Set<String> cashAccountIds) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(entryCriteria),
                Aggregation.unwind("lines"),
                Aggregation.match(Criteria.where("lines.accountId").in(cashAccountIds)),
                Aggregation.group()
                        .sum("lines.debitAmount").as("totalDebits")
                        .sum("lines.creditAmount").as("totalCredits")
        );

        AggregationResults<RawAccountTotals> res = mongoTemplate.aggregate(
                agg,
                JOURNAL_ENTRIES_COLLECTION,
                RawAccountTotals.class
        );
        RawAccountTotals mapped = res.getUniqueMappedResult();
        if (mapped == null) {
            return MonetaryAmount.ZERO;
        }
        return mapped.debits().subtract(mapped.credits());
    }

    private StatementLine toStatementLine(Account account, MonetaryAmount amount) {
        return StatementLine.leaf(
                account.getId(),
                account.getCode(),
                account.getName(),
                account.getType(),
                account.getNormalSide(),
                account.isContra(),
                account.getParentId(),
                1,
                amount.value()
        );
    }

    private record RawAccountTotals(String _id, Decimal128 totalDebits, Decimal128 totalCredits) {
        MonetaryAmount debits() {
            return totalDebits == null ? MonetaryAmount.ZERO : MonetaryAmount.of(totalDebits.bigDecimalValue());
        }

        MonetaryAmount credits() {
            return totalCredits == null ? MonetaryAmount.ZERO : MonetaryAmount.of(totalCredits.bigDecimalValue());
        }
    }

    private record RawCashFlowTotals(CashFlowId _id, Decimal128 totalDebits, Decimal128 totalCredits) {
        record CashFlowId(String accountId, CashFlowCategory cashFlowCategory) {}

        String accountId() {
            return _id != null ? _id.accountId() : null;
        }

        CashFlowCategory category() {
            return _id != null ? _id.cashFlowCategory() : CashFlowCategory.NONE;
        }

        MonetaryAmount debits() {
            return totalDebits == null ? MonetaryAmount.ZERO : MonetaryAmount.of(totalDebits.bigDecimalValue());
        }

        MonetaryAmount credits() {
            return totalCredits == null ? MonetaryAmount.ZERO : MonetaryAmount.of(totalCredits.bigDecimalValue());
        }
    }

    private record AccountActivity(Account account, MonetaryAmount debits, MonetaryAmount credits) {
        MonetaryAmount signedNormalBalance() {
            NormalSide effectiveSide = account.isContra()
                    ? account.getNormalSide().opposite()
                    : account.getNormalSide();

            return effectiveSide == NormalSide.DEBIT
                    ? debits.subtract(credits)
                    : credits.subtract(debits);
        }

        MonetaryAmount statementAmount() {
            if (account.getType() == AccountType.REVENUE) {
                return credits.subtract(debits);
            }
            if (account.getType() == AccountType.EXPENSE) {
                return debits.subtract(credits);
            }
            return signedNormalBalance();
        }
    }
}