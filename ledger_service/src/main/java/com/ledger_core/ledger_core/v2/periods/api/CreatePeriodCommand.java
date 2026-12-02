package com.ledger_core.ledger_core.v2.periods.api;

import java.time.Instant;

/**
 * Application command containing the data required to create an accounting
 * period.
 *
 * @param tenantId The owning tenant.
 * @param periodCode The tenant-scoped period code.
 * @param name The display name.
 * @param fiscalYear The fiscal year.
 * @param periodNumber The period's position in the fiscal year.
 * @param startDate The inclusive start timestamp.
 * @param endDate The exclusive end timestamp.
 * @param actor The user creating the period.
 * @author amanfoundongithub
 * @version 2.1.2
 */
public record CreatePeriodCommand(
        String tenantId,
        String periodCode,
        String name,
        int fiscalYear,
        int periodNumber,
        Instant startDate,
        Instant endDate,
        String actor
) {}