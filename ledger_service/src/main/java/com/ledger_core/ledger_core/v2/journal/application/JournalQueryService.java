package com.ledger_core.ledger_core.v2.journal.application;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.journal.api.JournalEntryResponse;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryDocument;
import com.ledger_core.ledger_core.v2.journal.infrastructure.JournalEntryRepositoryV2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Provides tenant-scoped query operations for v2 journal entries.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
@Service
@Transactional(readOnly = true)
public class JournalQueryService {

    private final JournalEntryRepositoryV2 journalEntryRepository;

    public JournalQueryService(JournalEntryRepositoryV2 journalEntryRepository) {
        this.journalEntryRepository = journalEntryRepository;
    }

    /**
     * Retrieves an entry by its identifier within a tenant.
     *
     * @param tenantId The owning tenant.
     * @param id The entry identifier.
     * @return The matching entry response.
     * @throws DomainException If no matching entry exists.
     */
    public JournalEntryResponse getById(String tenantId, String id) {
        JournalEntryDocument document = journalEntryRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new DomainException("Journal entry not found: " + id));
        return JournalEntryResponse.fromDomain(document.toDomain());
    }

    /**
     * Retrieves an entry by its business number within a tenant.
     *
     * @param tenantId The owning tenant.
     * @param entryNumber The business entry number.
     * @return The matching entry response.
     * @throws DomainException If no matching entry exists.
     */
    public JournalEntryResponse getByEntryNumber(String tenantId, String entryNumber) {
        JournalEntryDocument document = journalEntryRepository.findByTenantIdAndEntryNumber(tenantId, entryNumber)
                .orElseThrow(() -> new DomainException("Journal entry not found: " + entryNumber));
        return JournalEntryResponse.fromDomain(document.toDomain());
    }

    /**
     * Lists tenant entries, optionally filtered by status.
     *
     * @param tenantId The owning tenant.
     * @param status The optional entry status.
     * @param pageable The page and sort configuration.
     * @return A page of matching entry responses.
     */
    public Page<JournalEntryResponse> listEntries(String tenantId, EntryStatus status, Pageable pageable) {
        Page<JournalEntryDocument> documents = status == null
                ? journalEntryRepository.findByTenantId(tenantId, pageable)
                : journalEntryRepository.findByTenantIdAndStatus(tenantId, status, pageable);
        return documents.map(document -> JournalEntryResponse.fromDomain(document.toDomain()));
    }

    /**
     * Lists tenant entries that include a line for the specified account.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param pageable The page and sort configuration.
     * @return A page of matching entry responses.
     */
    public Page<JournalEntryResponse> listAccountLedgerEntries(
            String tenantId,
            String accountId,
            Pageable pageable
    ) {
        Page<JournalEntryDocument> documents = journalEntryRepository
                .findByTenantIdAndLinesAccountIdOrderByPostingDateDesc(tenantId, accountId, pageable);
        return documents.map(document -> JournalEntryResponse.fromDomain(document.toDomain()));
    }

    /**
     * Lists tenant entries in a period with the requested status.
     *
     * @param tenantId The owning tenant.
     * @param periodId The accounting period identifier.
     * @param status The entry status.
     * @return Matching entry responses.
     */
    public List<JournalEntryResponse> getPeriodEntries(String tenantId, String periodId, EntryStatus status) {
        return journalEntryRepository.findByTenantIdAndPeriodIdAndStatus(tenantId, periodId, status).stream()
                .map(document -> JournalEntryResponse.fromDomain(document.toDomain()))
                .toList();
    }
}
