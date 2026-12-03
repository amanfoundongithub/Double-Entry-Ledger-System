package com.ledger_core.ledger_core.v2.templates.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record InstantiateTemplateRequest(
        @DecimalMin(value = "0.01", message = "baseAmount must be positive")
        BigDecimal baseAmount,

        @Size(max = 64, message = "reference cannot exceed 64 characters")
        String reference,

        @Size(max = 500, message = "descriptionOverride cannot exceed 500 characters")
        String descriptionOverride,

        @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "periodId must follow 'YYYY-MM' format")
        String periodId,

        Instant postingDate
) {}