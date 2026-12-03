package com.ledger_core.ledger_core.v2.templates.infrastructure;

import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository("journalEntryTemplateRepositoryV2")
public interface JournalEntryTemplateRepository extends MongoRepository<JournalEntryTemplateDocument, String> {

    Optional<JournalEntryTemplateDocument> findByIdAndTenantId(String id, String tenantId);

    Optional<JournalEntryTemplateDocument> findByTenantIdAndCode(String tenantId, String code);

    boolean existsByTenantIdAndCode(String tenantId, String code);

    // Filter templates for UI picker
    Page<JournalEntryTemplateDocument> findByTenantIdAndActive(String tenantId, boolean active, Pageable pageable);

    Page<JournalEntryTemplateDocument> findByTenantIdAndCategoryAndActive(
            String tenantId,
            TemplateCategory category,
            boolean active,
            Pageable pageable
    );

    // Scheduler query: finds recurring templates that are due on or before today
    List<JournalEntryTemplateDocument> findByTenantIdAndActiveTrueAndScheduleNextRunDateLessThanEqual(
            String tenantId,
            LocalDate asOfDate
    );
}