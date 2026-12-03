package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record UpdateTemplateRequest(
        @NotBlank(message = "Template name is required")
        @Size(max = 120, message = "Name cannot exceed 120 characters")
        String name,

        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description,

        @NotBlank(message = "Default description is required")
        @Size(max = 500, message = "Default description cannot exceed 500 characters")
        String defaultDescription,

        @Size(max = 16, message = "Reference prefix cannot exceed 16 characters")
        String referencePrefix,

        @NotNull(message = "Category is required")
        TemplateCategory category,

        @NotEmpty(message = "Lines cannot be empty")
        @Size(min = 2, message = "Template must contain at least 2 lines")
        List<@Valid TemplateLineDef> lines,

        @Valid TemplateScheduleDto schedule,

        Map<String, String> metadata
) {
    public UpdateTemplateCommand toCommand(String tenantId, String templateId, String actor) {
        return new UpdateTemplateCommand(
                tenantId,
                templateId,
                name,
                description,
                defaultDescription,
                referencePrefix,
                category,
                lines,
                schedule != null ? schedule.toDomain() : null,
                metadata,
                actor
        );
    }
}