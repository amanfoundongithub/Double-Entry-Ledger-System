package com.ledger_core.ledger_core.v2.periods.application;

import com.ledger_core.ledger_core.v1.shared.exceptions.DomainException;
import com.ledger_core.ledger_core.v2.periods.api.CreatePeriodCommand;
import com.ledger_core.ledger_core.v2.periods.api.PeriodResponse;
import com.ledger_core.ledger_core.v2.periods.domain.AccountingPeriod;
import com.ledger_core.ledger_core.v2.periods.infrastructure.AccountingPeriodRepositoryV2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Creates and manages the lifecycle of v2 accounting periods.
 *
 * @author amanfoundongithub
 * @version 2.1.2
 */
@Service("periodCommandServiceV2")
public class PeriodCommandService {

    private static final Logger log = LoggerFactory.getLogger(PeriodCommandService.class);

    private final AccountingPeriodRepositoryV2 periodRepository;
    private final Clock clock;

    /**
     * Creates the service with its repository and time source.
     *
     * @param periodRepository The repository used to persist periods.
     * @param clock The clock used for audit timestamps.
     */
    public PeriodCommandService(AccountingPeriodRepositoryV2 periodRepository, Clock clock) {
        this.periodRepository = periodRepository;
        this.clock = clock;
    }

    /**
     * Creates a new period after checking its code and date range for conflicts.
     *
     * @param command The period creation data.
     * @return The created period response.
     * @throws DomainException If the code already exists or dates overlap.
     */
    @Transactional
    public PeriodResponse createPeriod(CreatePeriodCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        String tenantId = command.tenantId();
        String periodCode = command.periodCode().trim().toUpperCase();

        if (periodRepository.existsByTenantIdAndPeriodCode(tenantId, periodCode)) {
            throw new DomainException("Accounting period '" + periodCode + "' already exists for tenant: " + tenantId);
        }

        // Invariant: Period boundaries must never overlap within the same tenant
        List<AccountingPeriod> overlaps = periodRepository.findOverlappingPeriods(
                tenantId,
                command.startDate(),
                command.endDate()
        );
        if (!overlaps.isEmpty()) {
            throw new DomainException(String.format(
                    "Proposed dates [%s - %s) overlap with existing period '%s' [%s - %s)",
                    command.startDate(), command.endDate(),
                    overlaps.get(0).getPeriodCode(),
                    overlaps.get(0).getStartDate(), overlaps.get(0).getEndDate()
            ));
        }

        Instant now = Instant.now(clock);
        AccountingPeriod period = AccountingPeriod.create(
                tenantId,
                periodCode,
                command.name(),
                command.fiscalYear(),
                command.periodNumber(),
                command.startDate(),
                command.endDate(),
                command.actor(),
                now
        );

        AccountingPeriod saved = periodRepository.save(period);
        log.info("Created accounting period '{}' for fiscal year {} (tenant: {})", periodCode, command.fiscalYear(), tenantId);

        return PeriodResponse.from(saved);
    }

    /**
     * Starts the adjusting phase for an open period.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @param actor The user performing the transition.
     * @param reason The transition reason.
     * @return The updated period response.
     * @throws DomainException If the period does not exist or cannot transition.
     */
    @Transactional
    public PeriodResponse startAdjustments(String tenantId, String periodCode, String actor, String reason) {
        AccountingPeriod period = resolvePeriod(tenantId, periodCode);
        Instant now = Instant.now(clock);

        period.startAdjustments(actor, reason, now);
        AccountingPeriod saved = periodRepository.save(period);

        log.info("Transitioned period '{}' to ADJUSTING by {} (tenant: {})", periodCode, actor, tenantId);
        return PeriodResponse.from(saved);
    }

    /**
     * Closes an accounting period.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @param actor The user performing the transition.
     * @param reason The close reason.
     * @return The updated period response.
     * @throws DomainException If the period does not exist or cannot close.
     */
    @Transactional
    public PeriodResponse closePeriod(String tenantId, String periodCode, String actor, String reason) {
        AccountingPeriod period = resolvePeriod(tenantId, periodCode);
        Instant now = Instant.now(clock);

        period.close(actor, reason, now);
        AccountingPeriod saved = periodRepository.save(period);

        log.info("Closed accounting period '{}' by {} (tenant: {})", periodCode, actor, tenantId);
        return PeriodResponse.from(saved);
    }

    /**
     * Reopens a period and records the required audit justification.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @param actor The user performing the transition.
     * @param reason The reopen justification.
     * @return The updated period response.
     * @throws DomainException If the period does not exist or cannot reopen.
     */
    @Transactional
    public PeriodResponse reopenPeriod(String tenantId, String periodCode, String actor, String reason) {
        AccountingPeriod period = resolvePeriod(tenantId, periodCode);
        Instant now = Instant.now(clock);

        period.reopen(actor, reason, now);
        AccountingPeriod saved = periodRepository.save(period);

        log.warn("REOPENED accounting period '{}' by {}. Justification: '{}' (tenant: {})", 
                periodCode, actor, reason, tenantId);
        return PeriodResponse.from(saved);
    }

    /**
     * Permanently locks a closed period.
     *
     * @param tenantId The owning tenant.
     * @param periodCode The period code.
     * @param actor The user performing the transition.
     * @return The updated period response.
     * @throws DomainException If the period does not exist or cannot be locked.
     */
    @Transactional
    public PeriodResponse lockPeriod(String tenantId, String periodCode, String actor) {
        AccountingPeriod period = resolvePeriod(tenantId, periodCode);
        Instant now = Instant.now(clock);

        period.lock(actor, now);
        AccountingPeriod saved = periodRepository.save(period);

        log.info("Permanently LOCKED accounting period '{}' by {} (tenant: {})", periodCode, actor, tenantId);
        return PeriodResponse.from(saved);
    }

    private AccountingPeriod resolvePeriod(String tenantId, String periodCode) {
        return periodRepository.findByTenantIdAndPeriodCode(tenantId, periodCode.trim().toUpperCase())
                .orElseThrow(() -> new DomainException("Accounting period not found: " + periodCode));
    }
}