package com.ledger_core.ledger_core.v2.periods.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReopenPeriodRequest(
        @NotBlank(message = "Audit justification is mandatory when reopening a closed accounting period")
        @Size(max = 255, message = "reason cannot exceed 255 characters")
        String reason
) {}