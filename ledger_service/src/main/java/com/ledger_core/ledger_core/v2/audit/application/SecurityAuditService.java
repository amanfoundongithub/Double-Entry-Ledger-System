package com.ledger_core.ledger_core.v2.audit.application;

import com.ledger_core.ledger_core.shared.audit.CorrelationContext;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.audit.infrastructure.SecurityAuditRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Records and queries the security audit trail. Recording never fails the
 * calling operation.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Service
public class SecurityAuditService {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditService.class);

    private final SecurityAuditRepository repository;
    private final CorrelationContext correlationContext;
    private final Clock clock;

    public SecurityAuditService(SecurityAuditRepository repository, CorrelationContext correlationContext, Clock clock) {
        this.repository = repository;
        this.correlationContext = correlationContext;
        this.clock = clock;
    }

    /**
     * Appends an event to the audit trail.
     *
     * @param tenantId   The organization the event belongs to.
     * @param action     What happened.
     * @param actor      Who did it.
     * @param targetType The kind of record affected, or null.
     * @param targetId   The identifier of the record affected, or null.
     * @param detail     Free-form detail, or null.
     */
    public void record(String tenantId, Action action, String actor, String targetType, String targetId, String detail) {
        try {
            repository.save(new SecurityAuditEvent(
                    tenantId, action, truncate(actor, 254), targetType, targetId, truncate(detail, 500),
                    correlationContext.getCorrelationId(), clock.instant()));
        } catch (RuntimeException e) {
            log.error("Unable to record security audit event action={} tenantId={}", action, tenantId, e);
        }
    }

    private static String truncate(String value, int max) {
        return value != null && value.length() > max ? value.substring(0, max) : value;
    }

    /**
     * Lists audit events of an organization, newest first by default.
     *
     * @param tenantId The organization.
     * @param action   An optional action filter.
     * @param pageable The page and sort configuration.
     * @return A page of events.
     */
    public Page<SecurityAuditEvent> list(String tenantId, Action action, Pageable pageable) {
        return action == null
                ? repository.findByTenantId(tenantId, pageable)
                : repository.findByTenantIdAndAction(tenantId, action, pageable);
    }
}
