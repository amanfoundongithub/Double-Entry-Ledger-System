package com.ledger_core.ledger_core.v2.periods.api;

import com.ledger_core.ledger_core.v2.periods.domain.AccountingPeriod;
import com.ledger_core.ledger_core.v2.periods.domain.PeriodStatus;

import java.time.Instant;

/**
 * API representation of an accounting period and its audit information.
 *
 * @param id The persisted identifier.
 * @param version The persistence version.
 * @param tenantId The owning tenant.
 * @param periodCode The tenant-scoped period code.
 * @param name The display name.
 * @param fiscalYear The fiscal year.
 * @param periodNumber The period's position in the fiscal year.
 * @param startDate The inclusive start timestamp.
 * @param endDate The exclusive end timestamp.
 * @param status The lifecycle status.
 * @param closedAt The close timestamp, if closed.
 * @param closedBy The user who closed the period.
 * @param closeReason The close reason.
 * @param reopenedAt The reopen timestamp, if reopened.
 * @param reopenedBy The user who reopened the period.
 * @param reopenReason The reopen reason.
 * @param lockedAt The lock timestamp, if locked.
 * @param lockedBy The user who locked the period.
 * @param createdAt The creation timestamp.
 * @param createdBy The creator.
 * @param updatedAt The last-update timestamp.
 * @param updatedBy The last updater.
 * @author amanfoundongithub
 * @version 2.1.2
 */
public record PeriodResponse(
        String id,
        Long version,
        String tenantId,
        String periodCode,
        String name,
        int fiscalYear,
        int periodNumber,
        Instant startDate,
        Instant endDate,
        PeriodStatus status,
        Instant closedAt,
        String closedBy,
        String closeReason,
        Instant reopenedAt,
        String reopenedBy,
        String reopenReason,
        Instant lockedAt,
        String lockedBy,
        Instant createdAt,
        String createdBy,
        Instant updatedAt,
        String updatedBy
) {
    /**
     * Maps a period domain entity to its API representation.
     *
     * @param period The accounting period.
     * @return The corresponding response.
     */
    public static PeriodResponse from(AccountingPeriod period) {
        return new PeriodResponse(
                period.getId(),
                period.getVersion(),
                period.getTenantId(),
                period.getPeriodCode(),
                period.getName(),
                period.getFiscalYear(),
                period.getPeriodNumber(),
                period.getStartDate(),
                period.getEndDate(),
                period.getStatus(),
                period.getClosedAt(),
                period.getClosedBy(),
                period.getCloseReason(),
                period.getReopenedAt(),
                period.getReopenedBy(),
                period.getReopenReason(),
                period.getLockedAt(),
                period.getLockedBy(),
                period.getCreatedAt(),
                period.getCreatedBy(),
                period.getUpdatedAt(),
                period.getUpdatedBy()
        );
    }
}