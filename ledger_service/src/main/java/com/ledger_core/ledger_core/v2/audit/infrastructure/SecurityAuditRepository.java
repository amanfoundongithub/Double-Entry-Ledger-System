package com.ledger_core.ledger_core.v2.audit.infrastructure;

import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Persistence for security audit events.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public interface SecurityAuditRepository extends MongoRepository<SecurityAuditEvent, String> {

    Page<SecurityAuditEvent> findByTenantId(String tenantId, Pageable pageable);

    Page<SecurityAuditEvent> findByTenantIdAndAction(String tenantId, Action action, Pageable pageable);
}
