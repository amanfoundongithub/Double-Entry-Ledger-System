package com.ledger_core.ledger_core.v2.journal.application;

import com.ledger_core.ledger_core.outbox.application.DomainEventPublisher;
import com.ledger_core.ledger_core.v2.shared.money.MonetaryAmount;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountRepositoryV2;
import com.ledger_core.ledger_core.v2.journal.api.JournalEntryResponse;
import com.ledger_core.ledger_core.v2.journal.api.PostJournalEntryCommand;
import com.ledger_core.ledger_core.v2.journal.api.PostJournalLineCommand;
import com.ledger_core.ledger_core.v2.journal.api.ReverseJournalEntryCommand;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import com.ledger_core.ledger_core.v2.journal.domain.JournalEntry;
import com.ledger_core.ledger_core.v2.journal.domain.JournalLine;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryDocument;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryRepositoryV2;
import com.ledger_core.ledger_core.v2.periods.application.PeriodEnforcementService;
import com.ledger_core.ledger_core.v2.shared.sequence.SequenceGeneratorService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Validates, posts, and reverses v2 journal entries.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
@Service("journalPostingServiceV2")
public class JournalPostingService {

    private static final Logger log = LoggerFactory.getLogger(JournalPostingService.class);

    private final JournalEntryRepositoryV2 journalEntryRepository;
    private final PeriodEnforcementService periodEnforcementService;
    private final AccountRepositoryV2 accountRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final DomainEventPublisher domainEventPublisher;
    private final Clock clock;

    public JournalPostingService(
            JournalEntryRepositoryV2 journalEntryRepository,
            PeriodEnforcementService periodEnforcementService,
            AccountRepositoryV2 accountRepository,
            SequenceGeneratorService sequenceGenerator,
            DomainEventPublisher domainEventPublisher,
            Clock clock) {
        this.journalEntryRepository = journalEntryRepository;
        this.periodEnforcementService = periodEnforcementService;
        this.accountRepository = accountRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.domainEventPublisher = domainEventPublisher;
        this.clock = clock;
    }

    /**
     * Posts a balanced journal transaction with idempotency and batch account
     * validation.
     *
     * @param command The posting request.
     * @return The posted entry.
     */
    @Transactional
    public JournalEntryResponse postEntry(PostJournalEntryCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        String tenantId = command.tenantId();
        String idempotencyKey = command.idempotencyKey().trim();

        // 1. Idempotency Check: Return existing record if already processed
        Optional<JournalEntryDocument> existing = journalEntryRepository.findByTenantIdAndIdempotencyKey(tenantId,
                idempotencyKey);
        if (existing.isPresent()) {
            log.info("Idempotent replay detected for key: {} in tenant: {}", idempotencyKey, tenantId);
            return JournalEntryResponse.fromDomain(existing.get().toDomain());
        }

        Instant now = Instant.now(clock);
        Instant postingDate = command.postingDate() != null ? command.postingDate() : now;
        Instant transactionDate = command.transactionDate() != null ? command.transactionDate() : postingDate;
        EntryType entryType = command.entryType() != null ? command.entryType() : EntryType.STANDARD;

        // 2. Accounting Period Validation
        String periodId = resolvePeriodId(command.periodId(), postingDate);
        periodEnforcementService.assertPostingAllowed(
                tenantId,
                periodId,
                postingDate,
                entryType == EntryType.ADJUSTING
        );

        // 3. Batch Account Resolution (Prevents N+1 database queries)
        Map<String, Account> accountsLookup = resolveAccountsInBatch(tenantId, command.lines());

        // 4. Construct and Validate Journal Lines
        List<JournalLine> domainLines = buildAndValidateLines(command.lines(), accountsLookup, command.currency());

        // 5. Atomic Entry Number Generation
        String entryNumber = sequenceGenerator.nextJournalEntryNumber(tenantId, postingDate);

        JournalEntry entry = new JournalEntry(
                null,
                null,
                tenantId,
                entryNumber,
                command.reference(),
                command.sourceType() != null ? command.sourceType() : "MANUAL_JOURNAL",
                entryType,
                EntryStatus.POSTED,
                postingDate,
                transactionDate,
                command.description(),
                periodId,
                null,
                null,
                idempotencyKey,
                command.currency(),
                domainLines,
                MonetaryAmount.ZERO, // Computed and balance-verified inside JournalEntry constructor
                command.metadata() != null ? command.metadata() : Collections.emptyMap(),
                now,
                command.actor(),
                now);

        JournalEntryDocument saved = journalEntryRepository.save(JournalEntryDocument.fromDomain(entry));
        JournalEntry persistedDomain = saved.toDomain();

        // 6. Outbox Event Publishing
        domainEventPublisher.enqueueJournalEntryPosted(persistedDomain);

        log.info("Successfully posted journal entry: {} with total: {} {}",
                persistedDomain.entryNumber(), persistedDomain.totalAmount().value(), persistedDomain.currency());

        return JournalEntryResponse.fromDomain(persistedDomain);
    }

    /**
     * Creates an immutable reversal of an existing posted journal entry.
     *
     * @param command The reversal request.
     * @return The posted reversal entry.
     */
    @Transactional
    public JournalEntryResponse reverseEntry(ReverseJournalEntryCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        String tenantId = command.tenantId();

        JournalEntryDocument originalDoc = journalEntryRepository.findByIdAndTenantId(command.targetEntryId(), tenantId)
                .orElseThrow(() -> new DomainException("Journal entry not found: " + command.targetEntryId()));

        JournalEntry original = originalDoc.toDomain();

        Instant now = Instant.now(clock);
        String reversalPeriodId = resolvePeriodId(command.periodId(), now);
        periodEnforcementService.assertPostingAllowed(tenantId, reversalPeriodId, now);

        String reversalEntryNumber = sequenceGenerator.nextJournalEntryNumber(tenantId, now);

        // Build reversal symmetric counterpart
        JournalEntry reversalEntry = original.buildReversal(
                reversalEntryNumber,
                command.idempotencyKey(),
                command.reason(),
                command.actor(),
                now);

        // Save reversal entry
        JournalEntryDocument savedReversal = journalEntryRepository
                .save(JournalEntryDocument.fromDomain(reversalEntry));

        // Mark original entry as reversed with pointer to new entry
        JournalEntry updatedOriginal = original.markReversed(savedReversal.id(), now);
        journalEntryRepository.save(JournalEntryDocument.fromDomain(updatedOriginal));

        domainEventPublisher.enqueueJournalEntryPosted(savedReversal.toDomain());

        return JournalEntryResponse.fromDomain(savedReversal.toDomain());
    }

    /**
     * Resolves all referenced accounts in two tenant-scoped batch queries.
     *
     * @param tenantId     The owning tenant.
     * @param lineCommands The requested journal lines.
     * @return Accounts indexed by identifier and code.
     */
    private Map<String, Account> resolveAccountsInBatch(String tenantId, List<PostJournalLineCommand> lineCommands) {
        Set<String> accountIds = new HashSet<>();
        Set<String> accountCodes = new HashSet<>();

        for (PostJournalLineCommand line : lineCommands) {
            if (line.accountId() != null && !line.accountId().isBlank()) {
                accountIds.add(line.accountId().trim());
            } else if (line.accountCode() != null && !line.accountCode().isBlank()) {
                accountCodes.add(line.accountCode().trim().toUpperCase());
            } else {
                throw new DomainException("Every journal line must specify either an accountId or accountCode");
            }
        }

        Map<String, Account> lookup = new HashMap<>();

        if (!accountIds.isEmpty()) {
            accountRepository.findByTenantIdAndIdIn(tenantId, accountIds)
                    .forEach(acc -> {
                        lookup.put("ID:" + acc.getId(), acc);
                        lookup.put("CODE:" + acc.getCode(), acc);
                    });
        }

        if (!accountCodes.isEmpty()) {
            accountRepository.findByTenantIdAndCodeIn(tenantId, accountCodes)
                    .forEach(acc -> {
                        lookup.put("ID:" + acc.getId(), acc);
                        lookup.put("CODE:" + acc.getCode(), acc);
                    });
        }

        return lookup;
    }

    /**
     * Builds domain lines after validating account status and currency.
     *
     * @param lineCommands     The requested journal lines.
     * @param accountsLookup   Accounts indexed by identifier and code.
     * @param expectedCurrency The journal currency.
     * @return Validated journal lines.
     */
    private List<JournalLine> buildAndValidateLines(
            List<PostJournalLineCommand> lineCommands,
            Map<String, Account> accountsLookup,
            String expectedCurrency) {
        List<JournalLine> lines = new ArrayList<>();
        int lineNumber = 1;

        for (PostJournalLineCommand lineReq : lineCommands) {
            Account account;
            if (lineReq.accountId() != null && !lineReq.accountId().isBlank()) {
                account = accountsLookup.get("ID:" + lineReq.accountId().trim());
            } else {
                account = accountsLookup.get("CODE:" + lineReq.accountCode().trim().toUpperCase());
            }

            if (account == null) {
                throw new DomainException("Unresolvable account on line: " + lineNumber);
            }

            // Check posting barrier & active status
            account.validatePostable();

            // Validate currency matching
            if (!account.getCurrency().equalsIgnoreCase(expectedCurrency)) {
                throw new DomainException(String.format(
                        "Account '%s' currency (%s) does not match journal currency (%s)",
                        account.getCode(), account.getCurrency(), expectedCurrency));
            }

            MonetaryAmount debit = lineReq.debitAmount() != null ? MonetaryAmount.of(lineReq.debitAmount())
                    : MonetaryAmount.ZERO;
            MonetaryAmount credit = lineReq.creditAmount() != null ? MonetaryAmount.of(lineReq.creditAmount())
                    : MonetaryAmount.ZERO;

            CashFlowCategory cfCategory = lineReq.cashFlowCategory() != null
                    ? lineReq.cashFlowCategory()
                    : account.getCashFlowCategory();

            lines.add(new JournalLine(
                    lineNumber++,
                    account.getId(),
                    account.getCode(),
                    account.getName(),
                    account.getType(),
                    debit,
                    credit,
                    lineReq.memo(),
                    cfCategory,
                    lineReq.metadata() != null ? lineReq.metadata() : Collections.emptyMap()));
        }

        return lines;
    }

    /**
     * Uses the supplied period or derives a UTC year-month period from the date.
     *
     * @param requestedPeriodId The optional requested period.
     * @param postingDate       The date used to derive the period.
     * @return The resolved period identifier.
     */
    private String resolvePeriodId(String requestedPeriodId, Instant postingDate) {
        if (requestedPeriodId != null && !requestedPeriodId.isBlank()) {
            return requestedPeriodId.trim();
        }
        var localDate = postingDate.atZone(ZoneOffset.UTC).toLocalDate();
        return String.format("%04d-%02d", localDate.getYear(), localDate.getMonthValue());
    }
}