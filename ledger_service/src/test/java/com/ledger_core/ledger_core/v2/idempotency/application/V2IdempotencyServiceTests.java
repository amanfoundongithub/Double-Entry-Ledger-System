package com.ledger_core.ledger_core.v2.idempotency.application;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.idempotency.domain.IdempotencyRecord;
import com.ledger_core.ledger_core.v2.idempotency.domain.IdempotencyStatus;
import com.ledger_core.ledger_core.v2.idempotency.infrastructure.IdempotencyRepositoryV2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class V2IdempotencyServiceTests {

    @Mock
    private IdempotencyRepositoryV2 repository;

    private IdempotencyService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-20T17:15:00Z"), ZoneOffset.UTC);
        service = new IdempotencyService(repository, clock);
    }

    @Test
    void acquiresTenantScopedKeyAndStoresPendingRecord() {
        when(repository.findByTenantIdAndIdempotencyKey("tenant-a", "request-1"))
                .thenReturn(Optional.empty());

        assertTrue(service.tryAcquire(" tenant-a ", " request-1 ", "request-hash").isEmpty());

        ArgumentCaptor<IdempotencyRecord> recordCaptor = ArgumentCaptor.forClass(IdempotencyRecord.class);
        verify(repository).save(recordCaptor.capture());
        assertEquals("tenant-a", recordCaptor.getValue().tenantId());
        assertEquals("request-1", recordCaptor.getValue().idempotencyKey());
        assertEquals(IdempotencyStatus.PENDING, recordCaptor.getValue().status());
    }

    @Test
    void replaysCompletedResponseForMatchingTenantKeyAndPayload() {
        IdempotencyRecord completed = new IdempotencyRecord(
                "record-1",
                1L,
                "tenant-a",
                "request-1",
                "request-hash",
                IdempotencyStatus.COMPLETED,
                201,
                "{\"id\":\"entry-1\"}",
                null,
                Instant.parse("2026-11-20T17:15:00Z"),
                Instant.parse("2026-11-20T17:15:01Z")
        );
        when(repository.findByTenantIdAndIdempotencyKey("tenant-a", "request-1"))
                .thenReturn(Optional.of(completed));

        Optional<IdempotencyRecord> result = service.tryAcquire("tenant-a", "request-1", "request-hash");

        assertTrue(result.isPresent());
        assertEquals(201, result.get().responseStatusCode());
        assertEquals("{\"id\":\"entry-1\"}", result.get().responsePayload());
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsReuseOfTenantKeyWithDifferentPayload() {
        IdempotencyRecord completed = new IdempotencyRecord(
                "record-1",
                1L,
                "tenant-a",
                "request-1",
                "original-hash",
                IdempotencyStatus.COMPLETED,
                201,
                "{}",
                null,
                Instant.parse("2026-11-20T17:15:00Z"),
                Instant.parse("2026-11-20T17:15:01Z")
        );
        when(repository.findByTenantIdAndIdempotencyKey("tenant-a", "request-1"))
                .thenReturn(Optional.of(completed));

        assertThrows(
                DomainException.class,
                () -> service.tryAcquire("tenant-a", "request-1", "different-hash")
        );
    }
}
