package com.ledger_core.ledger_core.v2.periods.domain;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A tenant-owned accounting period with posting boundaries, lifecycle state,
 * and close, reopen, and lock audit details.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
@Document(collection = "accounting_periods_v2")
@CompoundIndexes({
        // Scoped uniqueness: one period code per tenant (e.g., tenantId + "2026-11")
        @CompoundIndex(name = "idx_tenant_period_code", def = "{'tenantId': 1, 'periodCode': 1}", unique = true),

        // Core temporal lookup for posting verification: find active period by date
        @CompoundIndex(name = "idx_tenant_dates", def = "{'tenantId': 1, 'startDate': 1, 'endDate': 1}"),

        // Fiscal year sequencing query
        @CompoundIndex(name = "idx_tenant_fy_seq", def = "{'tenantId': 1, 'fiscalYear': 1, 'periodNumber': 1}", unique = true)
})
public class AccountingPeriod {

    private static final Pattern PERIOD_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9._\\-]{1,32}$");

    @Id
    private String id;

    @Version
    private Long version;

    private String tenantId;
    private String periodCode;    // e.g., "2026-11" or "FY2026-M11"
    private String name;          // e.g., "November 2026"
    private int fiscalYear;       // e.g., 2026
    private int periodNumber;     // e.g., 1 to 12 (or 13 for year-end adjustments)

    private Instant startDate;
    private Instant endDate;
    private PeriodStatus status;

    // --- Close Audit Info ---
    private Instant closedAt;
    private String closedBy;
    private String closeReason;

    // --- Reopen Audit Info ---
    private Instant reopenedAt;
    private String reopenedBy;
    private String reopenReason;

    // --- Lock Audit Info ---
    private Instant lockedAt;
    private String lockedBy;

    // --- Standard Audit Trail ---
    @CreatedDate
    private Instant createdAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedDate
    private Instant updatedAt;

    @LastModifiedBy
    private String updatedBy;

    protected AccountingPeriod() {
    }

    /**
     * Creates an accounting period with its identity, boundaries, status, and
     * audit fields.
     *
     * @param id The persisted identifier.
     * @param tenantId The owning tenant.
     * @param periodCode The tenant-scoped period code.
     * @param name The display name.
     * @param fiscalYear The fiscal year.
     * @param periodNumber The period's position in the fiscal year.
     * @param startDate The inclusive start timestamp.
     * @param endDate The exclusive end timestamp.
     * @param status The initial lifecycle status.
     * @param createdAt The creation timestamp.
     * @param createdBy The creator.
     * @param updatedAt The last-update timestamp.
     * @param updatedBy The last updater.
     * @throws DomainException If the time boundaries are invalid.
     * @throws IllegalArgumentException If a required value or period attribute
     *         is invalid.
     */
    public AccountingPeriod(
            String id,
            String tenantId,
            String periodCode,
            String name,
            int fiscalYear,
            int periodNumber,
            Instant startDate,
            Instant endDate,
            PeriodStatus status,
            Instant createdAt,
            String createdBy,
            Instant updatedAt,
            String updatedBy
    ) {
        this.id = id;
        this.tenantId = requireNonBlank(tenantId, "tenantId");
        this.periodCode = validatePeriodCode(periodCode);
        this.name = requireNonBlank(name, "name");
        this.fiscalYear = validateFiscalYear(fiscalYear);
        this.periodNumber = validatePeriodNumber(periodNumber);

        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");
        if (!endDate.isAfter(startDate)) {
            throw new DomainException("AccountingPeriod endDate (" + endDate + ") must be after startDate (" + startDate + ")");
        }

        this.startDate = startDate;
        this.endDate = endDate;
        this.status = Objects.requireNonNull(status, "status is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.createdBy = requireNonBlank(createdBy, "createdBy");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.updatedBy = requireNonBlank(updatedBy, "updatedBy");
    }

    /**
     * Creates a new open accounting period and initializes its audit timestamps.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The tenant-scoped period code.
     * @param name The display name.
     * @param fiscalYear The fiscal year.
     * @param periodNumber The period's position in the fiscal year.
     * @param startDate The inclusive start timestamp.
     * @param endDate The exclusive end timestamp.
     * @param actor The creator and initial updater.
     * @param now The creation and update timestamp.
     * @return The new open period.
     */
    public static AccountingPeriod create(
            String tenantId,
            String periodCode,
            String name,
            int fiscalYear,
            int periodNumber,
            Instant startDate,
            Instant endDate,
            String actor,
            Instant now
    ) {
        Instant timestamp = Objects.requireNonNull(now, "timestamp is required");
        return new AccountingPeriod(
                null,
                tenantId,
                periodCode,
                name,
                fiscalYear,
                periodNumber,
                startDate,
                endDate,
                PeriodStatus.OPEN,
                timestamp,
                actor,
                timestamp,
                actor
        );
    }

    /**
     * Moves an open period to adjusting status. Standard postings are blocked
     * while adjusting postings remain allowed.
     *
     * @param actor The user performing the transition.
     * @param reason The transition reason.
     * @param now The transition timestamp.
     * @throws DomainException If the period is locked or is not open.
     */
    public void startAdjustments(String actor, String reason, Instant now) {
        assertNotLocked();
        if (this.status != PeriodStatus.OPEN) {
            throw new DomainException("Only OPEN periods can transition to ADJUSTING. Current: " + this.status);
        }
        this.status = PeriodStatus.ADJUSTING;
        this.updatedBy = requireNonBlank(actor, "actor");
        this.updatedAt = Objects.requireNonNull(now, "now is required");
    }

    /**
     * Closes the period and records the close audit information.
     *
     * @param actor The user closing the period.
     * @param reason The reason for closing the period.
     * @param now The close timestamp.
     * @throws DomainException If the period is locked.
     */
    public void close(String actor, String reason, Instant now) {
        assertNotLocked();
        if (this.status == PeriodStatus.CLOSED) {
            return;
        }
        this.status = PeriodStatus.CLOSED;
        this.closedAt = Objects.requireNonNull(now, "now is required");
        this.closedBy = requireNonBlank(actor, "actor");
        this.closeReason = requireNonBlank(reason, "reason");
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    /**
     * Reopens a period and records the justification for audit review.
     *
     * @param actor The user reopening the period.
     * @param reason The required reopening justification.
     * @param now The reopen timestamp.
     * @throws DomainException If the period is locked.
     */
    public void reopen(String actor, String reason, Instant now) {
        assertNotLocked();
        if (this.status == PeriodStatus.OPEN) {
            return;
        }
        this.status = PeriodStatus.OPEN;
        this.reopenedAt = Objects.requireNonNull(now, "now is required");
        this.reopenedBy = requireNonBlank(actor, "actor");
        this.reopenReason = requireNonBlank(reason, "reopenReason is mandatory for compliance");
        this.closedAt = null;
        this.closedBy = null;
        this.closeReason = null;
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    /**
     * Permanently locks a closed period.
     *
     * @param actor The user locking the period.
     * @param now The lock timestamp.
     * @throws DomainException If the period is not closed.
     */
    public void lock(String actor, Instant now) {
        if (this.status != PeriodStatus.CLOSED) {
            throw new DomainException("Period must be CLOSED before it can be LOCKED. Current: " + this.status);
        }
        this.status = PeriodStatus.LOCKED;
        this.lockedAt = Objects.requireNonNull(now, "now is required");
        this.lockedBy = requireNonBlank(actor, "actor");
        this.updatedBy = actor;
        this.updatedAt = now;
    }

    /**
     * Checks whether a timestamp falls within {@code [startDate, endDate)}.
     *
     * @param instant The timestamp to check.
     * @return {@code true} if the timestamp is within the period.
     */
    public boolean contains(Instant instant) {
        Objects.requireNonNull(instant, "instant cannot be null");
        return !instant.isBefore(startDate) && instant.isBefore(endDate);
    }

    /**
     * Validates the period boundaries and status for a journal posting.
     *
     * @param postingDate The posting timestamp.
     * @param isAdjustingEntry Whether the entry is an adjusting entry.
     * @throws DomainException If the date is outside the period or the current
     *         status prohibits this posting.
     */
    public void assertPostingAllowed(Instant postingDate, boolean isAdjustingEntry) {
        if (!contains(postingDate)) {
            throw new DomainException(String.format(
                    "Posting date %s is outside period boundaries [%s - %s) for period %s",
                    postingDate, startDate, endDate, periodCode
            ));
        }

        if (this.status == PeriodStatus.LOCKED) {
            throw new DomainException("Accounting period '" + periodCode + "' is permanently LOCKED against postings");
        }

        if (this.status == PeriodStatus.CLOSED) {
            throw new DomainException("Accounting period '" + periodCode + "' is CLOSED. Postings are prohibited");
        }

        if (this.status == PeriodStatus.ADJUSTING && !isAdjustingEntry) {
            throw new DomainException("Accounting period '" + periodCode + "' is in ADJUSTING state. Only adjusting entries are allowed");
        }
    }

    private void assertNotLocked() {
        if (this.status == PeriodStatus.LOCKED) {
            throw new DomainException("Accounting period '" + this.periodCode + "' is LOCKED and cannot be altered");
        }
    }

    private static String validatePeriodCode(String code) {
        String clean = requireNonBlank(code, "periodCode").toUpperCase();
        if (!PERIOD_CODE_PATTERN.matcher(clean).matches()) {
            throw new IllegalArgumentException("Invalid periodCode: " + code + ". Must be 1-32 alphanumeric characters, '.', '_', or '-'");
        }
        return clean;
    }

    private static int validateFiscalYear(int fy) {
        if (fy < 1970 || fy > 2100) {
            throw new IllegalArgumentException("Invalid fiscalYear: " + fy);
        }
        return fy;
    }

    private static int validatePeriodNumber(int num) {
        if (num < 1 || num > 13) {
            throw new IllegalArgumentException("Invalid periodNumber: " + num + ". Must be between 1 and 13");
        }
        return num;
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    /** @return The persisted period identifier. */
    public String getId() { return id; }
    /** @return The optimistic-locking version. */
    public Long getVersion() { return version; }
    /** @return The owning tenant identifier. */
    public String getTenantId() { return tenantId; }
    /** @return The tenant-scoped period code. */
    public String getPeriodCode() { return periodCode; }
    /** @return The period display name. */
    public String getName() { return name; }
    /** @return The fiscal year. */
    public int getFiscalYear() { return fiscalYear; }
    /** @return The period's position in the fiscal year. */
    public int getPeriodNumber() { return periodNumber; }
    /** @return The inclusive start timestamp. */
    public Instant getStartDate() { return startDate; }
    /** @return The exclusive end timestamp. */
    public Instant getEndDate() { return endDate; }
    /** @return The current lifecycle status. */
    public PeriodStatus getStatus() { return status; }
    /** @return The timestamp when the period was closed, or {@code null}. */
    public Instant getClosedAt() { return closedAt; }
    /** @return The user who closed the period, or {@code null}. */
    public String getClosedBy() { return closedBy; }
    /** @return The close reason, or {@code null}. */
    public String getCloseReason() { return closeReason; }
    /** @return The timestamp when the period was reopened, or {@code null}. */
    public Instant getReopenedAt() { return reopenedAt; }
    /** @return The user who reopened the period, or {@code null}. */
    public String getReopenedBy() { return reopenedBy; }
    /** @return The reopen reason, or {@code null}. */
    public String getReopenReason() { return reopenReason; }
    /** @return The timestamp when the period was locked, or {@code null}. */
    public Instant getLockedAt() { return lockedAt; }
    /** @return The user who locked the period, or {@code null}. */
    public String getLockedBy() { return lockedBy; }
    /** @return The creation timestamp. */
    public Instant getCreatedAt() { return createdAt; }
    /** @return The creator identifier. */
    public String getCreatedBy() { return createdBy; }
    /** @return The last-update timestamp. */
    public Instant getUpdatedAt() { return updatedAt; }
    /** @return The last updater identifier. */
    public String getUpdatedBy() { return updatedBy; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AccountingPeriod that)) return false;
        if (this.id != null && that.id != null) {
            return Objects.equals(this.id, that.id);
        }
        return Objects.equals(this.tenantId, that.tenantId) && Objects.equals(this.periodCode, that.periodCode);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(tenantId, periodCode);
    }
}