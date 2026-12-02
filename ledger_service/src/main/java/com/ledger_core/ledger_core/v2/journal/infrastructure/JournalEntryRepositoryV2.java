package com.ledger_core.ledger_core.v2.journal.infrastructure;

import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.domain.EntryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Tenant-scoped persistence queries for version 2 journal entries.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
public interface JournalEntryRepositoryV2 extends MongoRepository<JournalEntryDocument, String> {

    Optional<JournalEntryDocument> findByIdAndTenantId(String id, String tenantId);
    Optional<JournalEntryDocument> findByTenantIdAndEntryNumber(String tenantId, String entryNumber);
    Optional<JournalEntryDocument> findByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);
    List<JournalEntryDocument>     findByTenantIdAndLinesAccountIdAndStatusAndPostingDateBetweenOrderByPostingDateAsc(String tenantId, String accountId, EntryStatus status, Instant fromDate, Instant toDate);
    Page<JournalEntryDocument>     findByTenantIdAndLinesAccountIdOrderByPostingDateDesc(String tenantId, String accountId, Pageable pageable);
    List<JournalEntryDocument>     findByTenantIdAndPeriodIdAndStatus(String tenantId, String periodId, EntryStatus status);
    Page<JournalEntryDocument>     findByTenantIdAndPeriodId(String tenantId, String periodId, Pageable pageable);
    Optional<JournalEntryDocument> findByTenantIdAndReversalOfEntryId(String tenantId, String reversalOfEntryId);
    Page<JournalEntryDocument>     findByTenantId(String tenantId, Pageable pageable);
    Page<JournalEntryDocument>     findByTenantIdAndStatus(String tenantId, EntryStatus status, Pageable pageable);
    Page<JournalEntryDocument>     findByTenantIdAndPostingDateBetween(String tenantId, Instant fromDate, Instant toDate, Pageable pageable);

    boolean existsByTenantIdAndEntryNumber(String tenantId, String entryNumber);
    boolean existsByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);
    boolean existsByTenantIdAndPeriodIdAndEntryTypeAndStatus(String tenantId, String periodId, EntryType entryType, EntryStatus status);

    long countByTenantId(String tenantId);
    long countByTenantIdAndStatus(String tenantId, EntryStatus status);
}