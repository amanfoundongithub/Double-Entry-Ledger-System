package com.ledger_core.ledger_core.v2.accounts.api;

import com.ledger_core.ledger_core.reporting.api.AccountLedgerResponse;
import com.ledger_core.ledger_core.reporting.application.AccountLedgerService;
import com.ledger_core.ledger_core.v2.accounts.application.AccountCommandService;
import com.ledger_core.ledger_core.v2.accounts.application.AccountQueryService;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountAuditLogRepositoryV2;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * HTTP endpoints for managing version 2 accounts.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
@RestController
@RequestMapping("/api/v2/accounts")
public class Accountv2Controller {

    private final AccountCommandService commandService;
    private final AccountQueryService queryService;
    private final AccountLedgerService ledgerService;
    private final AccountAuditLogRepositoryV2 auditLogRepository;

    public Accountv2Controller(
            AccountCommandService commandService,
            AccountQueryService queryService,
            AccountLedgerService ledgerService,
            AccountAuditLogRepositoryV2 auditLogRepository
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.ledgerService = ledgerService;
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Creates an account.
     *
     * @param tenantId The owning tenant.
     * @param actor The actor creating the account.
     * @param request The validated account creation request.
     * @return The created account and its location.
     */
    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @Valid @RequestBody CreateAccountRequest request
    ) {
        AccountResponse response = commandService.createAccount(request.toCommand(tenantId, actor));
        URI location = URI.create("/api/v2/accounts/" + response.id());
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Updates account details.
     *
     * @param tenantId The owning tenant.
     * @param actor The actor making the change.
     * @param id The account identifier.
     * @param request The validated account update request.
     * @return The updated account.
     */
    @PutMapping("/{id}")
    public ResponseEntity<AccountResponse> updateAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @Valid @RequestBody UpdateAccountRequest request
    ) {
        AccountResponse response = commandService.updateAccount(request.toCommand(tenantId, id, actor));
        return ResponseEntity.ok(response);
    }

    /**
     * Deactivates an account.
     *
     * @param tenantId The owning tenant.
     * @param actor The actor making the change.
     * @param id The account identifier.
     * @param request The validated deactivation request.
     * @return The deactivated account.
     */
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<AccountResponse> deactivateAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @Valid @RequestBody DeactivateAccountRequest request
    ) {
        return ResponseEntity.ok(commandService.deactivateAccount(tenantId, id, actor, request.reason()));
    }

    /**
     * Activates an account.
     *
     * @param tenantId The owning tenant.
     * @param actor The actor making the change.
     * @param id The account identifier.
     * @param reason The reason for activation.
     * @return The activated account.
     */
    @PatchMapping("/{id}/activate")
    public ResponseEntity<AccountResponse> activateAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @RequestParam(defaultValue = "Manual reactivation") String reason
    ) {
        return ResponseEntity.ok(commandService.activateAccount(tenantId, id, actor, reason));
    }

    /**
     * Retrieves an account by identifier.
     *
     * @param tenantId The owning tenant.
     * @param id The account identifier.
     * @return The matching account.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getById(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(queryService.getById(tenantId, id));
    }

    /**
     * Retrieves an account by code.
     *
     * @param tenantId The owning tenant.
     * @param code The account code.
     * @return The matching account.
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<AccountResponse> getByCode(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String code
    ) {
        return ResponseEntity.ok(queryService.getByCode(tenantId, code));
    }

    /**
     * Lists accounts with optional type and active-status filters.
     *
     * @param tenantId The owning tenant.
     * @param type The optional account type filter.
     * @param activeOnly Whether to return only active accounts.
     * @param pageable The page and sort configuration.
     * @return A page of matching accounts.
     */
    @GetMapping
    public ResponseEntity<Page<AccountResponse>> listAccounts(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestParam(required = false) AccountType type,
            @RequestParam(required = false) Boolean activeOnly,
            @PageableDefault(size = 50, sort = "code", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listAccounts(tenantId, type, activeOnly, pageable));
    }

    /**
     * Retrieves the active chart of accounts as a hierarchy.
     *
     * @param tenantId The owning tenant.
     * @return The root account nodes and their descendants.
     */
    @GetMapping("/tree")
    public ResponseEntity<List<AccountTreeNode>> getChartOfAccountsTree(
            @RequestHeader("X-Tenant-ID") String tenantId
    ) {
        return ResponseEntity.ok(queryService.getChartOfAccountsTree(tenantId));
    }

    /**
     * Retrieves the audit history for an account.
     *
     * @param tenantId The owning tenant.
     * @param id The account identifier.
     * @param pageable The page and sort configuration.
     * @return A page of account audit records.
     */
    @GetMapping("/{id}/audit-logs")
    public ResponseEntity<Page<AccountAuditLog>> getAccountAuditTrail(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id,
            @PageableDefault(size = 20, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(
                auditLogRepository.findByTenantIdAndAccountIdOrderByTimestampDesc(tenantId, id, pageable)
        );
    }

    /**
     * Retrieves an account ledger for the requested date range.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param startDate The optional first ledger date.
     * @param endDate The optional last ledger date.
     * @return The account ledger.
     */
    @GetMapping("/{accountId}/ledger")
    public ResponseEntity<AccountLedgerResponse> getAccountLedger(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        // Enforce account belongs to tenant before fetching subledger
        queryService.getById(tenantId, accountId);

        LocalDate now = LocalDate.now(ZoneOffset.UTC);
        LocalDate effectiveStart = startDate != null ? startDate : now.withDayOfMonth(1);
        LocalDate effectiveEnd = endDate != null ? endDate : now;

        return ResponseEntity.ok(
                ledgerService.getAccountLedger(accountId, effectiveStart, effectiveEnd)
        );
    }
}