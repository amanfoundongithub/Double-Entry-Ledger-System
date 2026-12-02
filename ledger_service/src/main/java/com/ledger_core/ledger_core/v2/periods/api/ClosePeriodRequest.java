package com.ledger_core.ledger_core.v2.periods.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClosePeriodRequest(
        @NotBlank(message = "Audit reason is required when closing an accounting period")
        @Size(max = 255, message = "reason cannot exceed 255 characters")
        String reason
) {}