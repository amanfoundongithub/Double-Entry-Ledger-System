package com.ledger_core.ledger_core.v2.periods.application;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.periods.api.PeriodResponse;
import com.ledger_core.ledger_core.v2.periods.domain.AccountingPeriod;
import com.ledger_core.ledger_core.v2.periods.domain.PeriodStatus;
import com.ledger_core.ledger_core.v2.periods.infrastructure.AccountingPeriodRepositoryV2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Provides tenant-scoped read operations for v2 accounting periods.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
@Service("periodQueryServiceV2")
@Transactional(readOnly = true)
public class PeriodQueryService {

    private final AccountingPeriodRepositoryV2 periodRepository;

    /**
     * Creates the service using the v2 accounting-period repository.
     *
     * @param periodRepository The repository used to query periods.
     */
    public PeriodQueryService(AccountingPeriodRepositoryV2 periodRepository) {
        this.periodRepository = periodRepository;
    }

    /**
     * Retrieves a tenant period by its code.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @return The matching period response.
     * @throws DomainException If no matching period exists.
     */
    public PeriodResponse getByPeriodCode(String tenantId, String periodCode) {
        return periodRepository.findByTenantIdAndPeriodCode(tenantId, periodCode.trim().toUpperCase())
                .map(PeriodResponse::from)
                .orElseThrow(() -> new DomainException("Accounting period not found: " + periodCode));
    }

    /**
     * Retrieves the tenant period containing the specified timestamp.
     *
     * @param tenantId The owning tenant.
     * @param targetDate The timestamp to resolve.
     * @return The matching period response.
     * @throws DomainException If no period contains the timestamp.
     */
    public PeriodResponse getActivePeriodForDate(String tenantId, Instant targetDate) {
        return periodRepository.findActivePeriodForDate(tenantId, targetDate)
                .map(PeriodResponse::from)
                .orElseThrow(() -> new DomainException("No accounting period found enclosing date: " + targetDate));
    }

    /**
     * Lists a tenant's periods for a fiscal year in period-number order.
     *
     * @param tenantId The owning tenant.
     * @param fiscalYear The fiscal year.
     * @return The matching period responses.
     */
    public List<PeriodResponse> listFiscalYearPeriods(String tenantId, int fiscalYear) {
        return periodRepository.findByTenantIdAndFiscalYearOrderByPeriodNumberAsc(tenantId, fiscalYear).stream()
                .map(PeriodResponse::from)
                .toList();
    }

    /**
     * Lists a tenant's periods, optionally filtered by status.
     *
     * @param tenantId The owning tenant.
     * @param status The optional period status.
     * @param pageable The page and sort configuration.
     * @return A page of matching period responses.
     */
    public Page<PeriodResponse> listPeriods(String tenantId, PeriodStatus status, Pageable pageable) {
        Page<AccountingPeriod> page = (status != null)
                ? periodRepository.findByTenantIdAndStatus(tenantId, status, pageable)
                : periodRepository.findByTenantId(tenantId, pageable);

        return page.map(PeriodResponse::from);
    }
}