package com.ledger_core.ledger_core.v2.templates.application;

import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.domain.NormalSide;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountRepositoryV2;
import com.ledger_core.ledger_core.v2.templates.domain.JournalEntryTemplate;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateLineDef;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateSchedule.ScheduleFrequency;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateDocument;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JournalEntryTemplateCommandServiceTest {

    private static final String TENANT_ID = "tenant-1";
    private static final String TEMPLATE_ID = "template-1";
    private static final Instant NOW = Instant.parse("2026-01-15T00:00:00Z");

    @Test
    void advancesRecurringScheduleAfterPostWhenEnabled() {
        JournalEntryTemplateRepository repository = mock(JournalEntryTemplateRepository.class);
        JournalEntryTemplateDocument document = templateDocument(true);
        when(repository.findByIdAndTenantId(TEMPLATE_ID, TENANT_ID)).thenReturn(Optional.of(document));
        when(repository.save(any(JournalEntryTemplateDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        JournalEntryTemplateCommandService service = service(repository);

        service.advanceScheduleAfterPost(TENANT_ID, TEMPLATE_ID);

        ArgumentCaptor<JournalEntryTemplateDocument> saved = ArgumentCaptor.forClass(JournalEntryTemplateDocument.class);
        verify(repository).save(saved.capture());
        assertEquals(LocalDate.of(2026, 2, 1), saved.getValue().schedule().nextRunDate());
        assertEquals(LocalDate.of(2026, 1, 15), saved.getValue().schedule().lastRunDate());
    }

    @Test
    void doesNotAdvanceScheduleAfterPostWhenDisabled() {
        JournalEntryTemplateRepository repository = mock(JournalEntryTemplateRepository.class);
        when(repository.findByIdAndTenantId(TEMPLATE_ID, TENANT_ID)).thenReturn(Optional.of(templateDocument(false)));
        JournalEntryTemplateCommandService service = service(repository);

        service.advanceScheduleAfterPost(TENANT_ID, TEMPLATE_ID);

        verify(repository, never()).save(any(JournalEntryTemplateDocument.class));
    }

    private static JournalEntryTemplateCommandService service(JournalEntryTemplateRepository repository) {
        return new JournalEntryTemplateCommandService(
                repository,
                mock(AccountRepositoryV2.class),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private static JournalEntryTemplateDocument templateDocument(boolean autoAdvanceOnPost) {
        TemplateSchedule schedule = new TemplateSchedule(
                ScheduleFrequency.MONTHLY,
                1,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 1, 1),
                null,
                autoAdvanceOnPost
        );
        JournalEntryTemplate template = new JournalEntryTemplate(
                TEMPLATE_ID,
                1L,
                TENANT_ID,
                "RECURRING",
                "Recurring template",
                null,
                "Monthly posting",
                "JE-",
                "INR",
                TemplateCategory.REVENUE,
                false,
                true,
                List.of(
                        TemplateLineDef.fixed(
                                1, "1000", "Cash", AccountType.ASSET, NormalSide.DEBIT, BigDecimal.TEN, "Debit"
                        ),
                        TemplateLineDef.fixed(
                                2, "4000", "Revenue", AccountType.REVENUE, NormalSide.CREDIT, BigDecimal.TEN, "Credit"
                        )
                ),
                schedule,
                Map.of(),
                NOW,
                "test-user",
                NOW,
                "test-user"
        );
        return JournalEntryTemplateDocument.fromDomain(template);
    }
}
