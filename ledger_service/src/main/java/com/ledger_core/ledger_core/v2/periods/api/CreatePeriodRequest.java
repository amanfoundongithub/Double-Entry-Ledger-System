package com.ledger_core.ledger_core.v2.periods.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreatePeriodRequest(
        @NotBlank(message = "periodCode is required")
        @Pattern(regexp = "^[A-Za-z0-9._\\-]{1,32}$", message = "periodCode must be 1-32 alphanumeric characters, '.', '_', or '-'")
        String periodCode,

        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name cannot exceed 100 characters")
        String name,

        @Min(value = 1970, message = "fiscalYear must be 1970 or later")
        @Max(value = 2100, message = "fiscalYear must be 2100 or earlier")
        int fiscalYear,

        @Min(value = 1, message = "periodNumber must be at least 1")
        @Max(value = 13, message = "periodNumber cannot exceed 13")
        int periodNumber,

        @NotNull(message = "startDate is required")
        Instant startDate,

        @NotNull(message = "endDate is required")
        Instant endDate
) {
    public CreatePeriodCommand toCommand(String tenantId, String actor) {
        return new CreatePeriodCommand(
                tenantId,
                periodCode,
                name,
                fiscalYear,
                periodNumber,
                startDate,
                endDate,
                actor
        );
    }
}