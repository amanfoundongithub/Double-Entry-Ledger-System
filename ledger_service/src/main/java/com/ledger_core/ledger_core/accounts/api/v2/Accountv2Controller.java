package com.ledger_core.ledger_core.accounts.api.v2;

import com.ledger_core.ledger_core.accounts.application.v2.AccountCommandService;
import com.ledger_core.ledger_core.accounts.application.v2.AccountQueryService;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountAuditLog;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountType;
import com.ledger_core.ledger_core.accounts.infrastructure.v2.AccountAuditLogRepository;
import com.ledger_core.ledger_core.reporting.api.AccountLedgerResponse;
import com.ledger_core.ledger_core.reporting.application.AccountLedgerService;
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

@RestController
@RequestMapping("/api/v2/accounts")
public class Accountv2Controller {

    private final AccountCommandService commandService;
    private final AccountQueryService queryService;
    private final AccountLedgerService ledgerService;
    private final AccountAuditLogRepository auditLogRepository;

    public Accountv2Controller(
            AccountCommandService commandService,
            AccountQueryService queryService,
            AccountLedgerService ledgerService,
            AccountAuditLogRepository auditLogRepository
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.ledgerService = ledgerService;
        this.auditLogRepository = auditLogRepository;
    }

    // --- Write Operations (Commands) ---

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

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<AccountResponse> deactivateAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @Valid @RequestBody DeactivateAccountRequest request
    ) {
        return ResponseEntity.ok(commandService.deactivateAccount(tenantId, id, actor, request.reason()));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<AccountResponse> activateAccount(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestHeader(value = "X-User-ID", defaultValue = "SYSTEM") String actor,
            @PathVariable String id,
            @RequestParam(defaultValue = "Manual reactivation") String reason
    ) {
        return ResponseEntity.ok(commandService.activateAccount(tenantId, id, actor, reason));
    }

    // --- Read Operations (Queries) ---

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getById(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(queryService.getById(tenantId, id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<AccountResponse> getByCode(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String code
    ) {
        return ResponseEntity.ok(queryService.getByCode(tenantId, code));
    }

    @GetMapping
    public ResponseEntity<Page<AccountResponse>> listAccounts(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @RequestParam(required = false) AccountType type,
            @RequestParam(required = false) Boolean activeOnly,
            @PageableDefault(size = 50, sort = "code", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listAccounts(tenantId, type, activeOnly, pageable));
    }

    @GetMapping("/tree")
    public ResponseEntity<List<AccountTreeNode>> getChartOfAccountsTree(
            @RequestHeader("X-Tenant-ID") String tenantId
    ) {
        return ResponseEntity.ok(queryService.getChartOfAccountsTree(tenantId));
    }

    // --- Audit & Reporting Operations ---

    @GetMapping("/{id}/audit-logs")
    public ResponseEntity<Page<AccountAuditLog>> getAccountAuditTrail(
            @RequestHeader("X-Tenant-ID") String tenantId,
            @PathVariable String id,
            @PageableDefault(size = 20, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(auditLogRepository.findByTenantIdAndAccountIdOrderByTimestampDesc(tenantId, id, pageable));
    }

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