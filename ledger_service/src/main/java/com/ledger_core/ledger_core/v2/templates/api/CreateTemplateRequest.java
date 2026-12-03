package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public record CreateTemplateRequest(
        @NotBlank(message = "Template code is required")
        @Pattern(regexp = "^[A-Z0-9._\\-]{1,32}$", message = "Code must be 1-32 uppercase alphanumeric chars, '.', '_', or '-'")
        String code,

        @NotBlank(message = "Template name is required")
        @Size(max = 120, message = "Name cannot exceed 120 characters")
        String name,

        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description,

        @NotBlank(message = "Default journal description is required")
        @Size(max = 500, message = "Default description cannot exceed 500 characters")
        String defaultDescription,

        @Size(max = 16, message = "Reference prefix cannot exceed 16 characters")
        String referencePrefix,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a valid 3-letter ISO-4217 code")
        String currency,

        @NotNull(message = "Template category is required")
        TemplateCategory category,

        @NotEmpty(message = "Template must define lines")
        @Size(min = 2, message = "Template must define at least 2 lines (debit and credit legs)")
        List<@Valid TemplateLineDef> lines,

        @Valid TemplateScheduleDto schedule,

        Map<String, String> metadata
) {
    public CreateTemplateCommand toCommand(String tenantId, String actor) {
        return new CreateTemplateCommand(
                tenantId,
                code,
                name,
                description,
                defaultDescription,
                referencePrefix,
                currency,
                category,
                lines,
                schedule != null ? schedule.toDomain() : null,
                metadata,
                actor
        );
    }
}