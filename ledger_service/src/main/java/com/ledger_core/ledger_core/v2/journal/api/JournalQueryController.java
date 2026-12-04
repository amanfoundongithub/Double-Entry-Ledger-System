package com.ledger_core.ledger_core.v2.journal.api;

import com.ledger_core.ledger_core.v2.journal.application.JournalQueryService;
import com.ledger_core.ledger_core.v2.journal.domain.EntryStatus;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read endpoints for tenant-scoped v2 journal entries.
 *
 * @author amanfoundongithub
 * @version 2.1.1
 */
@RestController
@RequiresPermission(Permission.JOURNAL_READ)
@RequestMapping("/api/v2/journal-entries")
public class JournalQueryController {

    private final JournalQueryService queryService;

    public JournalQueryController(JournalQueryService queryService) {
        this.queryService = queryService;
    }

    /**
     * Retrieves a journal entry by its identifier.
     *
     * @param tenantId The owning tenant.
     * @param id The journal entry identifier.
     * @return The matching journal entry.
     */
    @GetMapping("/{id}")
    public ResponseEntity<JournalEntryResponse> getById(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(queryService.getById(tenantId, id));
    }

    /**
     * Retrieves a journal entry by its tenant-scoped business number.
     *
     * @param tenantId The owning tenant.
     * @param entryNumber The business entry number.
     * @return The matching journal entry.
     */
    @GetMapping("/number/{entryNumber}")
    public ResponseEntity<JournalEntryResponse> getByEntryNumber(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String entryNumber
    ) {
        return ResponseEntity.ok(queryService.getByEntryNumber(tenantId, entryNumber));
    }

    /**
     * Lists a tenant's journal entries, optionally filtered by status.
     *
     * @param tenantId The owning tenant.
     * @param status The optional entry status.
     * @param pageable The page and sort configuration.
     * @return A page of matching journal entries.
     */
    @GetMapping
    public ResponseEntity<Page<JournalEntryResponse>> listEntries(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false) EntryStatus status,
            @PageableDefault(size = 50, sort = "postingDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listEntries(tenantId, status, pageable));
    }

    /**
     * Lists journal entries containing a line for the specified account.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param pageable The page and sort configuration.
     * @return A page of matching journal entries.
     */
    @GetMapping("/account/{accountId}")
    public ResponseEntity<Page<JournalEntryResponse>> listByAccount(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String accountId,
            @PageableDefault(size = 50, sort = "postingDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listAccountLedgerEntries(tenantId, accountId, pageable));
    }

    /**
     * Lists entries in an accounting period with the requested status.
     *
     * @param tenantId The owning tenant.
     * @param periodId The accounting period identifier.
     * @param status The status to filter by, defaulting to {@code POSTED}.
     * @return Matching journal entries.
     */
    @GetMapping("/period/{periodId}")
    public ResponseEntity<List<JournalEntryResponse>> listByPeriod(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String periodId,
            @RequestParam(defaultValue = "POSTED") EntryStatus status
    ) {
        return ResponseEntity.ok(queryService.getPeriodEntries(tenantId, periodId, status));
    }
}
