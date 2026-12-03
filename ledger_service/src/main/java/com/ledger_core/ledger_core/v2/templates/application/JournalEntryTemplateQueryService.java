package com.ledger_core.ledger_core.v2.templates.application;

import com.ledger_core.ledger_core.v2.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.templates.api.TemplateResponse;
import com.ledger_core.ledger_core.v2.templates.domain.TemplateCategory;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateDocument;
import com.ledger_core.ledger_core.v2.templates.infrastructure.JournalEntryTemplateRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class JournalEntryTemplateQueryService {

    private final JournalEntryTemplateRepository templateRepo;

    public JournalEntryTemplateQueryService(JournalEntryTemplateRepository templateRepo) {
        this.templateRepo = templateRepo;
    }

    public TemplateResponse getById(String tenantId, String id) {
        return templateRepo.findByIdAndTenantId(id, tenantId)
                .map(JournalEntryTemplateDocument::toDomain)
                .map(TemplateResponse::fromDomain)
                .orElseThrow(() -> new DomainException("Template not found with id: " + id));
    }

    public TemplateResponse getByCode(String tenantId, String code) {
        return templateRepo.findByTenantIdAndCode(tenantId, code.trim().toUpperCase())
                .map(JournalEntryTemplateDocument::toDomain)
                .map(TemplateResponse::fromDomain)
                .orElseThrow(() -> new DomainException("Template not found with code: " + code));
    }

    public Page<TemplateResponse> listTemplates(
            String tenantId,
            TemplateCategory category,
            boolean activeOnly,
            Pageable pageable
    ) {
        Page<JournalEntryTemplateDocument> docs;
        if (category != null) {
            docs = templateRepo.findByTenantIdAndCategoryAndActive(tenantId, category, activeOnly, pageable);
        } else {
            docs = templateRepo.findByTenantIdAndActive(tenantId, activeOnly, pageable);
        }
        return docs.map(JournalEntryTemplateDocument::toDomain).map(TemplateResponse::fromDomain);
    }

    public List<TemplateResponse> findDueRecurringTemplates(String tenantId, LocalDate asOfDate) {
        return templateRepo.findByTenantIdAndActiveTrueAndScheduleNextRunDateLessThanEqual(tenantId, asOfDate).stream()
                .map(JournalEntryTemplateDocument::toDomain)
                .map(TemplateResponse::fromDomain)
                .toList();
    }
}