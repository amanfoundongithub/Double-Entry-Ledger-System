package com.ledger_core.ledger_core.v2.templates.application;

import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountRepositoryV2;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.templates.api.CreateTemplateCommand;
import com.ledger_core.ledger_core.v2.templates.api.TemplateResponse;
import com.ledger_core.ledger_core.v2.templates.api.UpdateTemplateCommand;
import com.ledger_core.ledger_core.v2.templates.domain.JournalEntryTemplate;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateDocument;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class JournalEntryTemplateCommandService {

    private static final Logger log = LoggerFactory.getLogger(JournalEntryTemplateCommandService.class);

    private final JournalEntryTemplateRepository templateRepo;
    private final AccountRepositoryV2 accountRepo;
    private final Clock clock;

    public JournalEntryTemplateCommandService(
            JournalEntryTemplateRepository templateRepo,
            AccountRepositoryV2 accountRepo,
            Clock clock
    ) {
        this.templateRepo = templateRepo;
        this.accountRepo = accountRepo;
        this.clock = clock;
    }

    @Transactional
    public TemplateResponse createCustomTemplate(CreateTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "cmd cannot be null");
        String tenantId = cmd.tenantId();
        String normalizedCode = cmd.code().trim().toUpperCase();

        if (templateRepo.existsByTenantIdAndCode(tenantId, normalizedCode)) {
            throw new DomainException("Template with code '" + normalizedCode + "' already exists for tenant: " + tenantId);
        }

        validateReferencedAccounts(tenantId, cmd.lines(), cmd.currency());

        Instant now = Instant.now(clock);
        JournalEntryTemplate template = JournalEntryTemplate.create(
                tenantId,
                normalizedCode,
                cmd.name().trim(),
                cmd.description(),
                cmd.defaultDescription(),
                cmd.referencePrefix() != null ? cmd.referencePrefix().trim() : "JE-",
                cmd.currency(),
                cmd.category(),
                cmd.lines(),
                cmd.schedule(),
                cmd.metadata(),
                cmd.actor(),
                now
        );

        JournalEntryTemplateDocument saved = templateRepo.save(JournalEntryTemplateDocument.fromDomain(template));
        log.info("Created template '{}' ({}) in tenant: {}", normalizedCode, cmd.name(), tenantId);
        return TemplateResponse.fromDomain(saved.toDomain());
    }

    @Transactional
    public TemplateResponse updateTemplate(UpdateTemplateCommand cmd) {
        Objects.requireNonNull(cmd, "cmd cannot be null");
        JournalEntryTemplate template = resolveTemplate(cmd.tenantId(), cmd.templateId());

        validateReferencedAccounts(cmd.tenantId(), cmd.lines(), template.getCurrency());

        Instant now = Instant.now(clock);
        template.updateDetails(
                cmd.name().trim(),
                cmd.description(),
                cmd.defaultDescription(),
                cmd.referencePrefix(),
                cmd.category(),
                cmd.lines(),
                cmd.schedule(),
                cmd.metadata(),
                cmd.actor(),
                now
        );

        JournalEntryTemplateDocument saved = templateRepo.save(JournalEntryTemplateDocument.fromDomain(template));
        log.info("Updated template '{}' in tenant: {}", template.getCode(), cmd.tenantId());
        return TemplateResponse.fromDomain(saved.toDomain());
    }

    @Transactional
    public TemplateResponse advanceSchedule(String tenantId, String templateId, LocalDate executionDate) {
        JournalEntryTemplate template = resolveTemplate(tenantId, templateId);
        return advanceSchedule(template, executionDate);
    }

    @Transactional
    public void advanceScheduleAfterPost(String tenantId, String templateId) {
        JournalEntryTemplate template = resolveTemplate(tenantId, templateId);
        if (!template.getSchedule().isRecurring() || !template.getSchedule().autoAdvanceOnPost()) {
            return;
        }
        advanceSchedule(template, LocalDate.now(clock));
    }

    private TemplateResponse advanceSchedule(JournalEntryTemplate template, LocalDate executionDate) {
        Instant now = Instant.now(clock);
        LocalDate effectiveRunDate = executionDate != null ? executionDate : LocalDate.now(clock);

        template.recordScheduleExecution(effectiveRunDate, now);
        JournalEntryTemplateDocument saved = templateRepo.save(JournalEntryTemplateDocument.fromDomain(template));

        log.info("Advanced schedule for template '{}'. Next run date: {}", 
                template.getCode(), template.getSchedule().nextRunDate());
        return TemplateResponse.fromDomain(saved.toDomain());
    }

    @Transactional
    public TemplateResponse deactivateTemplate(String tenantId, String templateId, String actor) {
        JournalEntryTemplate template = resolveTemplate(tenantId, templateId);
        template.deactivate(actor, Instant.now(clock));
        JournalEntryTemplateDocument saved = templateRepo.save(JournalEntryTemplateDocument.fromDomain(template));
        return TemplateResponse.fromDomain(saved.toDomain());
    }

    @Transactional
    public TemplateResponse activateTemplate(String tenantId, String templateId, String actor) {
        JournalEntryTemplate template = resolveTemplate(tenantId, templateId);
        template.activate(actor, Instant.now(clock));
        JournalEntryTemplateDocument saved = templateRepo.save(JournalEntryTemplateDocument.fromDomain(template));
        return TemplateResponse.fromDomain(saved.toDomain());
    }

    @Transactional
    public void deleteTemplate(String tenantId, String templateId) {
        JournalEntryTemplate template = resolveTemplate(tenantId, templateId);
        if (template.isSystemPreset()) {
            throw new DomainException("System preset templates cannot be deleted");
        }
        templateRepo.deleteById(template.getId());
        log.info("Deleted template '{}' from tenant: {}", template.getCode(), tenantId);
    }

    private void validateReferencedAccounts(String tenantId, List<TemplateLineDef> lines, String expectedCurrency) {
        Set<String> accountCodes = lines.stream()
                .map(TemplateLineDef::accountCode)
                .map(String::trim)
                .map(String::toUpperCase)
                .collect(Collectors.toSet());

        List<Account> accounts = accountRepo.findByTenantIdAndCodeIn(tenantId, accountCodes);
        Map<String, Account> accountMap = accounts.stream()
                .collect(Collectors.toMap(Account::getCode, a -> a));

        for (String code : accountCodes) {
            Account acc = accountMap.get(code);
            if (acc == null) {
                throw new DomainException("Referenced account code does not exist in chart of accounts: " + code);
            }
            if (!acc.isActive()) {
                throw new DomainException("Cannot bind inactive account '" + code + "' to template");
            }
            if (!acc.getCurrency().equalsIgnoreCase(expectedCurrency)) {
                throw new DomainException(String.format(
                        "Account '%s' currency (%s) does not match template currency (%s)",
                        code, acc.getCurrency(), expectedCurrency
                ));
            }
        }
    }

    private JournalEntryTemplate resolveTemplate(String tenantId, String templateId) {
        return templateRepo.findByIdAndTenantId(templateId, tenantId)
                .map(JournalEntryTemplateDocument::toDomain)
                .orElseThrow(() -> new DomainException("Template not found: " + templateId));
    }
}