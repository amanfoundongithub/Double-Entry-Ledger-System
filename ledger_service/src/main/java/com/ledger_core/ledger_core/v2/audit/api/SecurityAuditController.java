package com.ledger_core.ledger_core.v2.audit.api;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read access to the security audit trail of an organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/audit-logs")
public class SecurityAuditController {

    private final SecurityAuditService auditService;

    /**
     * Lists security audit events, newest first.
     *
     * @param tenantId The effective organization.
     * @param action   An optional action filter.
     * @param pageable The page and sort configuration.
     * @return A page of audit events.
     */
    @RequiresPermission(Permission.AUDIT_READ)
    @GetMapping
    public ResponseEntity<Page<SecurityAuditEvent>> listEvents(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false) Action action,
            @PageableDefault(size = 50, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(auditService.list(tenantId, action, pageable));
    }
}
