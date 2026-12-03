package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule.ScheduleFrequency;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;

public record TemplateScheduleDto(
        ScheduleFrequency frequency,
        @Min(1) Integer interval,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate nextRunDate,
        Boolean autoAdvanceOnPost
) {
    public TemplateSchedule toDomain() {
        return new TemplateSchedule(
                frequency,
                interval != null ? interval : 1,
                startDate,
                endDate,
                nextRunDate,
                null,
                Boolean.TRUE.equals(autoAdvanceOnPost)
        );
    }
}
