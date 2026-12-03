package com.ledger_core.ledger_core.v2.templates.api;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule.ScheduleFrequency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateScheduleDtoTest {

    @Test
    void mapsScheduleRequestToDomainWithDefaults() {
        TemplateScheduleDto dto = new TemplateScheduleDto(
                ScheduleFrequency.MONTHLY,
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 2, 1),
                true
        );

        var schedule = dto.toDomain();

        assertEquals(ScheduleFrequency.MONTHLY, schedule.frequency());
        assertEquals(1, schedule.interval());
        assertEquals(LocalDate.of(2026, 1, 1), schedule.startDate());
        assertEquals(LocalDate.of(2026, 12, 31), schedule.endDate());
        assertEquals(LocalDate.of(2026, 2, 1), schedule.nextRunDate());
        assertNull(schedule.lastRunDate());
        assertTrue(schedule.autoAdvanceOnPost());
    }

    @Test
    void defaultsAutoAdvanceToFalse() {
        TemplateScheduleDto dto = new TemplateScheduleDto(
                ScheduleFrequency.NONE,
                null,
                null,
                null,
                null,
                null
        );

        assertFalse(dto.toDomain().autoAdvanceOnPost());
    }
}
