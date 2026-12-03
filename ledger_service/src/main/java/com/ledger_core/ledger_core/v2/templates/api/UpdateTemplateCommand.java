package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule;

import java.util.List;
import java.util.Map;

public record UpdateTemplateCommand(
        String tenantId,
        String templateId,
        String name,
        String description,
        String defaultDescription,
        String referencePrefix,
        TemplateCategory category,
        List<TemplateLineDef> lines,
        TemplateSchedule schedule,
        Map<String, String> metadata,
        String actor
) {}