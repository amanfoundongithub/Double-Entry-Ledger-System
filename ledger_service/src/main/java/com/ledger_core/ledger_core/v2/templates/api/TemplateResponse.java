package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.JournalEntryTemplate;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record TemplateResponse(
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
    public static TemplateResponse fromDomain(JournalEntryTemplate t) {
        return new TemplateResponse(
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
                t.getLines(),
                t.getSchedule(),
                t.getMetadata(),
                t.getCreatedAt(),
                t.getCreatedBy(),
                t.getUpdatedAt(),
                t.getUpdatedBy()
        );
    }
}