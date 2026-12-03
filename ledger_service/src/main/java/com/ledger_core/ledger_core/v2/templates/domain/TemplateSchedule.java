package com.ledger_core.ledger_core.v2.templates.domain;

import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;

import java.time.LocalDate;
import java.util.Objects;

public record TemplateSchedule(
        ScheduleFrequency frequency,
        int interval,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate nextRunDate,
        LocalDate lastRunDate,
        boolean autoAdvanceOnPost
) {
    public enum ScheduleFrequency {
        NONE,
        WEEKLY,
        BIWEEKLY,
        MONTHLY,
        QUARTERLY,
        SEMI_ANNUALLY,
        YEARLY
    }

    public TemplateSchedule {
        frequency = frequency != null ? frequency : ScheduleFrequency.NONE;
        if (interval < 1) {
            throw new DomainException("Schedule interval must be at least 1");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new DomainException("Schedule endDate cannot be before startDate");
        }
    }

    public static TemplateSchedule unscheduled() {
        return new TemplateSchedule(ScheduleFrequency.NONE, 1, null, null, null, null, false);
    }

    public boolean isRecurring() {
        return frequency != ScheduleFrequency.NONE && nextRunDate != null;
    }

    public boolean isDue(LocalDate asOfDate) {
        if (!isRecurring() || nextRunDate == null) {
            return false;
        }
        if (endDate != null && asOfDate.isAfter(endDate)) {
            return false;
        }
        return !nextRunDate.isAfter(asOfDate);
    }

    public TemplateSchedule advanceSchedule(LocalDate runDate) {
        if (!isRecurring() || nextRunDate == null) {
            return this;
        }

        LocalDate next = switch (frequency) {
            case NONE -> nextRunDate;
            case WEEKLY -> nextRunDate.plusWeeks(interval);
            case BIWEEKLY -> nextRunDate.plusWeeks(interval * 2L);
            case MONTHLY -> nextRunDate.plusMonths(interval);
            case QUARTERLY -> nextRunDate.plusMonths(interval * 3L);
            case SEMI_ANNUALLY -> nextRunDate.plusMonths(interval * 6L);
            case YEARLY -> nextRunDate.plusYears(interval);
        };

        if (endDate != null && next.isAfter(endDate)) {
            next = null; // Reached end of schedule
        }

        return new TemplateSchedule(
                this.frequency,
                this.interval,
                this.startDate,
                this.endDate,
                next,
                Objects.requireNonNull(runDate, "runDate is required"),
                this.autoAdvanceOnPost
        );
    }
}