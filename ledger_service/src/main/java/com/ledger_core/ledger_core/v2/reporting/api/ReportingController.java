package com.ledger_core.ledger_core.v2.reporting.api;

import com.ledger_core.ledger_core.v2.reporting.application.AccountLedgerService;
import com.ledger_core.ledger_core.v2.reporting.application.StatementEngineService;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * HTTP endpoints for v2 financial statements and account ledger reports.
 *
 * @author amanfoundongithub
 * @version 2.1.5
 */
@RestController("reportingControllerV2")
@RequiresPermission(Permission.REPORT_READ)
@RequestMapping("/api/v2/reports")
public class ReportingController {

    private final StatementEngineService statementEngineService;
    private final AccountLedgerService accountLedgerService;
    private final Clock clock;

    /**
     * Creates the controller with the v2 reporting services and clock.
     *
     * @param statementEngineService The financial statement service.
     * @param accountLedgerService The account ledger service.
     * @param clock The clock used for default report dates.
     */
    public ReportingController(
            StatementEngineService statementEngineService,
            AccountLedgerService accountLedgerService,
            Clock clock
    ) {
        this.statementEngineService = statementEngineService;
        this.accountLedgerService = accountLedgerService;
        this.clock = clock;
    }

    /**
     * Generates a trial balance as of a date.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency.
     * @param asOfDate The optional report cutoff timestamp.
     * @param periodId The optional accounting period identifier.
     * @return The trial balance response.
     */
    @GetMapping("/trial-balance")
    public ResponseEntity<TrialBalanceResponse> getTrialBalance(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false, defaultValue = "INR") String currency,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant asOfDate,
            @RequestParam(required = false) String periodId
    ) {
        Instant effectiveAsOfDate = asOfDate != null ? asOfDate : Instant.now(clock);
        return ResponseEntity.ok(
                statementEngineService.getTrialBalance(tenantId, currency, effectiveAsOfDate, periodId)
        );
    }

    /**
     * Generates an income statement for a date range.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency.
     * @param startDate The start timestamp.
     * @param endDate The end timestamp.
     * @return The income statement response.
     */
    @GetMapping("/income-statement")
    public ResponseEntity<IncomeStatementResponse> getIncomeStatement(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false, defaultValue = "INR") String currency,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate
    ) {
        return ResponseEntity.ok(
                statementEngineService.getIncomeStatement(tenantId, currency, startDate, endDate)
        );
    }

    /**
     * Generates a balance sheet as of a date.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency.
     * @param asOfDate The optional report cutoff timestamp.
     * @return The balance sheet response.
     */
    @GetMapping("/balance-sheet")
    public ResponseEntity<BalanceSheetResponse> getBalanceSheet(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false, defaultValue = "INR") String currency,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant asOfDate
    ) {
        Instant effectiveAsOfDate = asOfDate != null ? asOfDate : Instant.now(clock);
        return ResponseEntity.ok(
                statementEngineService.getBalanceSheet(tenantId, currency, effectiveAsOfDate)
        );
    }

    /**
     * Generates a cash-flow statement for a date range.
     *
     * @param tenantId The owning tenant.
     * @param currency The report currency.
     * @param startDate The start timestamp.
     * @param endDate The end timestamp.
     * @return The cash-flow statement response.
     */
    @GetMapping("/cash-flow")
    public ResponseEntity<CashFlowStatementResponse> getCashFlowStatement(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false, defaultValue = "INR") String currency,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate
    ) {
        return ResponseEntity.ok(
                statementEngineService.getCashFlowStatement(tenantId, currency, startDate, endDate)
        );
    }

    /**
     * Generates an account subledger with running balances.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param startDate The optional first included date.
     * @param endDate The optional last included date.
     * @return The account ledger response.
     */
    @GetMapping("/account-ledger/{accountId}")
    public ResponseEntity<AccountLedgerResponse> getAccountLedger(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        LocalDate today = LocalDate.now(clock.getZone() != null ? clock.getZone() : ZoneOffset.UTC);
        LocalDate effectiveStart = startDate != null ? startDate : today.withDayOfMonth(1);
        LocalDate effectiveEnd = endDate != null ? endDate : today;

        return ResponseEntity.ok(
                accountLedgerService.getAccountLedger(tenantId, accountId, effectiveStart, effectiveEnd)
        );
    }
}