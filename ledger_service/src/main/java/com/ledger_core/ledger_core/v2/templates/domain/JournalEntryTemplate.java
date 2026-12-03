package com.ledger_core.ledger_core.v2.templates.domain;

import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public class JournalEntryTemplate {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9._\\-]{1,32}$");

    private String id;
    private Long version;
    private String tenantId;
    private String code;
    private String name;
    private String description;
    private String defaultDescription;
    private String referencePrefix;
    private String currency;
    private TemplateCategory category;
    private boolean systemPreset;
    private boolean active;
    private List<TemplateLineDef> lines;
    private TemplateSchedule schedule;
    private Map<String, String> metadata;

    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    protected JournalEntryTemplate() {}

    public JournalEntryTemplate(
            String id,
            Long version,
            String tenantId,
            String code,
            String name,
            String description,
            String defaultDescription,
            String referencePrefix,
            String currency,
            TemplateCategory category,
            boolean systemPreset,
            boolean active,
            List<TemplateLineDef> lines,
            TemplateSchedule schedule,
            Map<String, String> metadata,
            Instant createdAt,
            String createdBy,
            Instant updatedAt,
            String updatedBy
    ) {
        this.id = id;
        this.version = version;
        this.tenantId = requireNonBlank(tenantId, "tenantId");
        this.code = validateCode(code);
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.defaultDescription = defaultDescription;
        this.referencePrefix = referencePrefix;
        this.currency = validateCurrency(currency);
        this.category = Objects.requireNonNull(category, "category is required");
        this.systemPreset = systemPreset;
        this.active = active;
        this.schedule = schedule != null ? schedule : TemplateSchedule.unscheduled();
        this.metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();

        this.lines = validateAndSortLines(lines);

        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.createdBy = requireNonBlank(createdBy, "createdBy");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.updatedBy = requireNonBlank(updatedBy, "updatedBy");
    }

    public static JournalEntryTemplate create(
            String tenantId,
            String code,
            String name,
            String description,
            String defaultDescription,
            String referencePrefix,
            String currency,
            TemplateCategory category,
            List<TemplateLineDef> lines,
            TemplateSchedule schedule,
            Map<String, String> metadata,
            String actor,
            Instant now
    ) {
        return new JournalEntryTemplate(
                null,
                null,
                tenantId,
                code,
                name,
                description,
                defaultDescription,
                referencePrefix,
                currency,
                category,
                false,
                true,
                lines,
                schedule,
                metadata,
                now,
                actor,
                now,
                actor
        );
    }

    public void updateDetails(
            String name,
            String description,
            String defaultDescription,
            String referencePrefix,
            TemplateCategory category,
            List<TemplateLineDef> lines,
            TemplateSchedule schedule,
            Map<String, String> metadata,
            String actor,
            Instant now
    ) {
        if (this.systemPreset) {
            throw new DomainException("System preset templates cannot be modified");
        }
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.defaultDescription = defaultDescription;
        this.referencePrefix = referencePrefix;
        this.category = Objects.requireNonNull(category, "category is required");
        this.lines = validateAndSortLines(lines);
        this.schedule = schedule != null ? schedule : TemplateSchedule.unscheduled();
        this.metadata = metadata != null ? Map.copyOf(metadata) : Collections.emptyMap();
        this.updatedBy = requireNonBlank(actor, "actor");
        this.updatedAt = Objects.requireNonNull(now, "now is required");
    }

    public void deactivate(String actor, Instant now) {
        if (this.systemPreset) {
            throw new DomainException("System preset templates cannot be deactivated");
        }
        this.active = false;
        this.updatedBy = requireNonBlank(actor, "actor");
        this.updatedAt = Objects.requireNonNull(now, "now is required");
    }

    public void activate(String actor, Instant now) {
        this.active = true;
        this.updatedBy = requireNonBlank(actor, "actor");
        this.updatedAt = Objects.requireNonNull(now, "now is required");
    }

    public void recordScheduleExecution(LocalDate executionDate, Instant now) {
        this.schedule = this.schedule.advanceSchedule(executionDate);
        this.updatedAt = Objects.requireNonNull(now, "now is required");
        this.updatedBy = "SYSTEM_SCHEDULER";
    }

    private static List<TemplateLineDef> validateAndSortLines(List<TemplateLineDef> rawLines) {
        if (rawLines == null || rawLines.size() < 2) {
            throw new DomainException("A journal entry template must define at least 2 lines");
        }

        List<TemplateLineDef> sorted = new ArrayList<>(rawLines);
        sorted.sort(Comparator.comparingInt(TemplateLineDef::lineNumber));

        boolean hasDebit = false;
        boolean hasCredit = false;
        int debitBalancingLegs = 0;
        int creditBalancingLegs = 0;
        BigDecimal debitPercentTotal = BigDecimal.ZERO;
        BigDecimal creditPercentTotal = BigDecimal.ZERO;

        for (int i = 0; i < sorted.size(); i++) {
            TemplateLineDef line = sorted.get(i);
            if (line.lineNumber() != i + 1) {
                throw new DomainException("Template line numbers must be strictly sequential starting from 1");
            }

            if (line.side() == NormalSide.DEBIT) {
                hasDebit = true;
                if (line.balancingLeg()) debitBalancingLegs++;
                if (line.allocationType() == TemplateAllocationType.PERCENT) {
                    debitPercentTotal = debitPercentTotal.add(line.percentValue());
                }
            } else {
                hasCredit = true;
                if (line.balancingLeg()) creditBalancingLegs++;
                if (line.allocationType() == TemplateAllocationType.PERCENT) {
                    creditPercentTotal = creditPercentTotal.add(line.percentValue());
                }
            }
        }

        if (!hasDebit || !hasCredit) {
            throw new DomainException("Template must contain at least one DEBIT and one CREDIT leg");
        }

        if (debitBalancingLegs > 1 || creditBalancingLegs > 1) {
            throw new DomainException("Template cannot have more than 1 BALANCING leg per side");
        }

        BigDecimal hundred = new BigDecimal("100.00");
        if (debitPercentTotal.compareTo(hundred) > 0 || creditPercentTotal.compareTo(hundred) > 0) {
            throw new DomainException("Total allocation percentage on either side cannot exceed 100%");
        }

        return Collections.unmodifiableList(sorted);
    }

    private static String validateCode(String rawCode) {
        String code = requireNonBlank(rawCode, "code").toUpperCase();
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new DomainException("Template code must be 1-32 alphanumeric characters, '.', '_', or '-'");
        }
        return code;
    }

    private static String validateCurrency(String rawCurrency) {
        String clean = requireNonBlank(rawCurrency, "currency").toUpperCase();
        try {
            Currency.getInstance(clean);
            return clean;
        } catch (IllegalArgumentException e) {
            throw new DomainException("Invalid ISO-4217 currency: " + rawCurrency);
        }
    }

    private static String requireNonBlank(String val, String name) {
        if (val == null || val.isBlank()) {
            throw new DomainException(name + " must not be blank");
        }
        return val.trim();
    }

    // --- Getters ---

    public String getId() { return id; }
    public Long getVersion() { return version; }
    public String getTenantId() { return tenantId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getDefaultDescription() { return defaultDescription; }
    public String getReferencePrefix() { return referencePrefix; }
    public String getCurrency() { return currency; }
    public TemplateCategory getCategory() { return category; }
    public boolean isSystemPreset() { return systemPreset; }
    public boolean isActive() { return active; }
    public List<TemplateLineDef> getLines() { return lines; }
    public TemplateSchedule getSchedule() { return schedule; }
    public Map<String, String> getMetadata() { return metadata; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}