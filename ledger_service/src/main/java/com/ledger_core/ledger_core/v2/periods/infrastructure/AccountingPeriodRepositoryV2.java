package com.ledger_core.ledger_core.v2.periods.infrastructure;

import com.ledger_core.ledger_core.v2.periods.domain.AccountingPeriod;
import com.ledger_core.ledger_core.v2.periods.domain.PeriodStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Tenant-scoped persistence queries for version 2 accounting periods.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
public interface AccountingPeriodRepositoryV2 extends MongoRepository<AccountingPeriod, String> {

    /**
     * Finds a period by identifier within a tenant.
     *
     * @param id The period identifier.
     * @param tenantId The owning tenant.
     * @return The matching period, if found.
     */
    Optional<AccountingPeriod> findByIdAndTenantId(String id, String tenantId);

    /**
     * Finds a period by its tenant-scoped code.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @return The matching period, if found.
     */
    Optional<AccountingPeriod> findByTenantIdAndPeriodCode(String tenantId, String periodCode);

    /**
     * Finds the tenant period containing the timestamp, using an inclusive start
     * and exclusive end boundary.
     *
     * @param tenantId The owning tenant.
     * @param postingDate The posting timestamp.
     * @return The matching period, if found.
     */
    @Query("{ 'tenantId': ?0, 'startDate': { '$lte': ?1 }, 'endDate': { '$gt': ?1 } }")
    Optional<AccountingPeriod> findActivePeriodForDate(String tenantId, Instant postingDate);

    /**
     * Finds tenant periods overlapping the proposed date range.
     *
     * @param tenantId The owning tenant.
     * @param newStartDate The inclusive proposed start.
     * @param newEndDate The exclusive proposed end.
     * @return Periods whose date ranges overlap the proposal.
     */
    @Query("{ 'tenantId': ?0, 'startDate': { '$lt': ?2 }, 'endDate': { '$gt': ?1 } }")
    List<AccountingPeriod> findOverlappingPeriods(String tenantId, Instant newStartDate, Instant newEndDate);

    /**
     * Lists a tenant's fiscal-year periods in period-number order.
     *
     * @param tenantId The owning tenant.
     * @param fiscalYear The fiscal year.
     * @return The matching periods in ascending period order.
     */
    List<AccountingPeriod> findByTenantIdAndFiscalYearOrderByPeriodNumberAsc(String tenantId, int fiscalYear);

    /**
     * Lists a tenant's periods by start timestamp.
     *
     * @param tenantId The owning tenant.
     * @return The matching periods in ascending start-date order.
     */
    List<AccountingPeriod> findByTenantIdOrderByStartDateAsc(String tenantId);

    /**
     * Retrieves a page of periods for a tenant.
     *
     * @param tenantId The owning tenant.
     * @param pageable The page and sort configuration.
     * @return A page of matching periods.
     */
    Page<AccountingPeriod> findByTenantId(String tenantId, Pageable pageable);

    /**
     * Retrieves a page of tenant periods with the requested status.
     *
     * @param tenantId The owning tenant.
     * @param status The period status.
     * @param pageable The page and sort configuration.
     * @return A page of matching periods.
     */
    Page<AccountingPeriod> findByTenantIdAndStatus(String tenantId, PeriodStatus status, Pageable pageable);

    /**
     * Checks whether the tenant already has a period with the given code.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @return {@code true} if a matching period exists.
     */
    boolean existsByTenantIdAndPeriodCode(String tenantId, String periodCode);

    /**
     * Checks whether the tenant has a period in the fiscal year whose status
     * differs from the specified status.
     *
     * @param tenantId The owning tenant.
     * @param fiscalYear The fiscal year.
     * @param status The status to exclude.
     * @return {@code true} if such a period exists.
     */
    boolean existsByTenantIdAndFiscalYearAndStatusNot(String tenantId, int fiscalYear, PeriodStatus status);
}