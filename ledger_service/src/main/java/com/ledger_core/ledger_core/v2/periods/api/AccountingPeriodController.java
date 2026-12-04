package com.ledger_core.ledger_core.v2.periods.api;

import com.ledger_core.ledger_core.v2.periods.application.PeriodCommandService;
import com.ledger_core.ledger_core.v2.periods.application.PeriodQueryService;
import com.ledger_core.ledger_core.v2.periods.domain.PeriodStatus;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@RestController("accountingPeriodControllerV2")
@RequestMapping("/api/v2/periods")
public class AccountingPeriodController {

    private final PeriodCommandService commandService;
    private final PeriodQueryService queryService;

    public AccountingPeriodController(
            PeriodCommandService commandService,
            PeriodQueryService queryService
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
    }

    // --- Write Operations (Commands) ---

    @PostMapping
    @RequiresPermission(Permission.PERIOD_MANAGE)
    public ResponseEntity<PeriodResponse> createPeriod(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader(value = HeaderConstants.X_USER_ID_KEY, defaultValue = "SYSTEM") String actor,
            @Valid @RequestBody CreatePeriodRequest request
    ) {
        PeriodResponse response = commandService.createPeriod(request.toCommand(tenantId, actor));
        return ResponseEntity.created(URI.create("/api/v2/periods/" + response.periodCode())).body(response);
    }

    @PatchMapping("/{periodCode}/start-adjustments")
    @RequiresPermission(Permission.PERIOD_MANAGE)
    public ResponseEntity<PeriodResponse> startAdjustments(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader(value = HeaderConstants.X_USER_ID_KEY, defaultValue = "SYSTEM") String actor,
            @PathVariable String periodCode,
            @Valid @RequestBody ClosePeriodRequest request
    ) {
        return ResponseEntity.ok(commandService.startAdjustments(tenantId, periodCode, actor, request.reason()));
    }

    @PatchMapping("/{periodCode}/close")
    @RequiresPermission(Permission.PERIOD_MANAGE)
    public ResponseEntity<PeriodResponse> closePeriod(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader(value = HeaderConstants.X_USER_ID_KEY, defaultValue = "SYSTEM") String actor,
            @PathVariable String periodCode,
            @Valid @RequestBody ClosePeriodRequest request
    ) {
        return ResponseEntity.ok(commandService.closePeriod(tenantId, periodCode, actor, request.reason()));
    }

    @PatchMapping("/{periodCode}/reopen")
    @RequiresPermission(Permission.PERIOD_REOPEN)
    public ResponseEntity<PeriodResponse> reopenPeriod(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader(value = HeaderConstants.X_USER_ID_KEY, defaultValue = "SYSTEM") String actor,
            @PathVariable String periodCode,
            @Valid @RequestBody ReopenPeriodRequest request
    ) {
        return ResponseEntity.ok(commandService.reopenPeriod(tenantId, periodCode, actor, request.reason()));
    }

    @PatchMapping("/{periodCode}/lock")
    @RequiresPermission(Permission.PERIOD_REOPEN)
    public ResponseEntity<PeriodResponse> lockPeriod(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestHeader(value = HeaderConstants.X_USER_ID_KEY, defaultValue = "SYSTEM") String actor,
            @PathVariable String periodCode
    ) {
        return ResponseEntity.ok(commandService.lockPeriod(tenantId, periodCode, actor));
    }

    // --- Read Operations (Queries) ---

    @GetMapping("/{periodCode}")
    @RequiresPermission(Permission.PERIOD_READ)
    public ResponseEntity<PeriodResponse> getByPeriodCode(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String periodCode
    ) {
        return ResponseEntity.ok(queryService.getByPeriodCode(tenantId, periodCode));
    }

    @GetMapping
    @RequiresPermission(Permission.PERIOD_READ)
    public ResponseEntity<Page<PeriodResponse>> listPeriods(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false) PeriodStatus status,
            @PageableDefault(size = 24, sort = "startDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(queryService.listPeriods(tenantId, status, pageable));
    }

    @GetMapping("/fiscal-year/{fiscalYear}")
    @RequiresPermission(Permission.PERIOD_READ)
    public ResponseEntity<List<PeriodResponse>> listFiscalYearPeriods(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable int fiscalYear
    ) {
        return ResponseEntity.ok(queryService.listFiscalYearPeriods(tenantId, fiscalYear));
    }

    @GetMapping("/lookup")
    @RequiresPermission(Permission.PERIOD_READ)
    public ResponseEntity<PeriodResponse> resolvePeriodByDate(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant date
    ) {
        return ResponseEntity.ok(queryService.getActivePeriodForDate(tenantId, date));
    }
}