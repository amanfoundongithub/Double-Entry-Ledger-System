package com.ledger_core.ledger_core.v2.periods.application;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.periods.domain.AccountingPeriod;
import com.ledger_core.ledger_core.v2.periods.infrastructure.AccountingPeriodRepositoryV2;
import com.ledger_core.ledger_core.v2.shared.exceptions.PeriodClosedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

/**
 * Validates whether tenant journal postings are allowed by an accounting period.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
@Service("periodEnforcementServiceV2")
@Transactional(readOnly = true)
public class PeriodEnforcementService {

    private final AccountingPeriodRepositoryV2 periodRepository;

    /**
     * Creates the service using the v2 accounting-period repository.
     *
     * @param periodRepository The repository used to resolve periods.
     */
    public PeriodEnforcementService(AccountingPeriodRepositoryV2 periodRepository) {
        this.periodRepository = periodRepository;
    }

    /**
     * Asserts that a standard journal entry can be posted to the target period.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code, or blank to resolve by posting date.
     * @param postingDate The posting timestamp.
     * @throws DomainException If the period cannot be resolved or disallows posting.
     * @throws PeriodClosedException If the period is closed or locked.
     */
    public void assertPostingAllowed(String tenantId, String periodCode, Instant postingDate) {
        assertPostingAllowed(tenantId, periodCode, postingDate, false);
    }

    /**
     * Asserts that an entry can be posted, accounting for whether it is an
     * adjusting entry.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code, or blank to resolve by posting date.
     * @param postingDate The posting timestamp.
     * @param isAdjusting Whether this is an adjusting entry.
     * @throws DomainException If the period cannot be resolved or disallows posting.
     * @throws PeriodClosedException If the period is closed or locked.
     */
    public void assertPostingAllowed(String tenantId, String periodCode, Instant postingDate, boolean isAdjusting) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(postingDate, "postingDate is required");

        AccountingPeriod period;
        if (periodCode != null && !periodCode.isBlank()) {
            period = periodRepository.findByTenantIdAndPeriodCode(tenantId, periodCode.trim().toUpperCase())
                    .orElseThrow(() -> new DomainException("Accounting period '" + periodCode + "' does not exist for tenant: " + tenantId));
        } else {
            period = periodRepository.findActivePeriodForDate(tenantId, postingDate)
                    .orElseThrow(() -> new DomainException("No open accounting period found enclosing posting date: " + postingDate));
        }

        try {
            period.assertPostingAllowed(postingDate, isAdjusting);
        } catch (DomainException ex) {
            if (!period.getStatus().allowsAnyPosting()) {
                throw new PeriodClosedException(period.getPeriodCode(), period.getStatus().name());
            }
            throw ex;
        }
    }
}