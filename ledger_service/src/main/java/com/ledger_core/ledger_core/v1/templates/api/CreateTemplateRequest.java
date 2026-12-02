package com.ledger_core.ledger_core.v1.templates.api;

import com.ledger_core.ledger_core.v1.templates.domain.JournalEntryTemplate.TemplateSchedule.ScheduleFrequency;
import com.ledger_core.ledger_core.v1.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v1.templates.domain.TemplateLineDef;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record CreateTemplateRequest(
    @NotBlank String code,
    @NotBlank String name,
    String description,
    @NotBlank String defaultDescription,
    String referencePrefix,
    @NotNull TemplateCategory category,
    @NotEmpty List<TemplateLineDef> lines,
    TemplateScheduleDto schedule
) {
    public record TemplateScheduleDto(
        ScheduleFrequency frequency,
        Integer interval,
        LocalDate nextRunDate,
        Boolean autoAdvanceOnPost
    ) {}
}