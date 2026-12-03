package com.ledger_core.ledger_core.v2.templates.infrastructure;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.CashFlowCategory;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.templates.domain.JournalEntryTemplate;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateAllocationType;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule.ScheduleFrequency;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Document(collection = "journal_entry_templates_v2")
@CompoundIndexes({
        // Scoped uniqueness per organization
        @CompoundIndex(name = "idx_tenant_template_code", def = "{'tenantId': 1, 'code': 1}", unique = true),
        // Fast scheduler lookup for recurring entries due for execution
        @CompoundIndex(name = "idx_tenant_schedule_next_run", def = "{'tenantId': 1, 'active': 1, 'schedule.nextRunDate': 1}"),
        // Category and status filtering for UI template selector
        @CompoundIndex(name = "idx_tenant_category_active", def = "{'tenantId': 1, 'category': 1, 'active': 1}")
})
public record JournalEntryTemplateDocument(
        @Id String id,
        @Version Long version,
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
        List<TemplateLineDefDocument> lines,
        TemplateScheduleDocument schedule,
        Map<String, String> metadata,
        @CreatedDate Instant createdAt,
        @CreatedBy String createdBy,
        @LastModifiedDate Instant updatedAt,
        @LastModifiedBy String updatedBy
) {
    public record TemplateLineDefDocument(
            int lineNumber,
            String accountCode,
            String accountName,
            AccountType accountType,
            NormalSide side,
            CashFlowCategory cashFlowCategory,
            String defaultMemo,
            TemplateAllocationType allocationType,
            BigDecimal fixedAmount,
            BigDecimal percentValue,
            boolean balancingLeg,
            Map<String, String> metadata
    ) {
        public static TemplateLineDefDocument fromDomain(TemplateLineDef l) {
            return new TemplateLineDefDocument(
                    l.lineNumber(),
                    l.accountCode(),
                    l.accountName(),
                    l.accountType(),
                    l.side(),
                    l.cashFlowCategory(),
                    l.defaultMemo(),
                    l.allocationType(),
                    l.fixedAmount(),
                    l.percentValue(),
                    l.balancingLeg(),
                    l.metadata() != null ? Map.copyOf(l.metadata()) : Collections.emptyMap()
            );
        }

        public TemplateLineDef toDomain() {
            return new TemplateLineDef(
                    lineNumber,
                    accountCode,
                    accountName,
                    accountType,
                    side,
                    cashFlowCategory,
                    defaultMemo,
                    allocationType,
                    fixedAmount,
                    percentValue,
                    balancingLeg,
                    metadata != null ? Map.copyOf(metadata) : Collections.emptyMap()
            );
        }
    }

    public record TemplateScheduleDocument(
            ScheduleFrequency frequency,
            int interval,
            LocalDate startDate,
            LocalDate endDate,
            LocalDate nextRunDate,
            LocalDate lastRunDate,
            boolean autoAdvanceOnPost
    ) {
        public static TemplateScheduleDocument fromDomain(TemplateSchedule s) {
            if (s == null) return null;
            return new TemplateScheduleDocument(
                    s.frequency(),
                    s.interval(),
                    s.startDate(),
                    s.endDate(),
                    s.nextRunDate(),
                    s.lastRunDate(),
                    s.autoAdvanceOnPost()
            );
        }

        public TemplateSchedule toDomain() {
            return new TemplateSchedule(
                    frequency != null ? frequency : ScheduleFrequency.NONE,
                    interval > 0 ? interval : 1,
                    startDate,
                    endDate,
                    nextRunDate,
                    lastRunDate,
                    autoAdvanceOnPost
            );
        }
    }

    public static JournalEntryTemplateDocument fromDomain(JournalEntryTemplate t) {
        return new JournalEntryTemplateDocument(
                t.getId(),
                t.getVersion(),
                t.getTenantId(),
                t.getCode(),
                t.getName(),
                t.getDescription(),
                t.getDefaultDescription(),
                t.getReferencePrefix(),
                t.getCurrency(),
                t.getCategory(),
                t.isSystemPreset(),
                t.isActive(),
                t.getLines().stream().map(TemplateLineDefDocument::fromDomain).toList(),
                TemplateScheduleDocument.fromDomain(t.getSchedule()),
                t.getMetadata() != null ? Map.copyOf(t.getMetadata()) : Collections.emptyMap(),
                t.getCreatedAt(),
                t.getCreatedBy(),
                t.getUpdatedAt(),
                t.getUpdatedBy()
        );
    }

    public JournalEntryTemplate toDomain() {
        return new JournalEntryTemplate(
                id,
                version,
                tenantId,
                code,
                name,
                description,
                defaultDescription,
                referencePrefix,
                currency,
                category,
                systemPreset,
                active,
                lines != null ? lines.stream().map(TemplateLineDefDocument::toDomain).toList() : Collections.emptyList(),
                schedule != null ? schedule.toDomain() : TemplateSchedule.unscheduled(),
                metadata != null ? Map.copyOf(metadata) : Collections.emptyMap(),
                createdAt,
                createdBy,
                updatedAt,
                updatedBy
        );
    }
}