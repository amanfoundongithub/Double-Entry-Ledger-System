package com.ledger_core.ledger_core.accounts.infrastructure.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AccountAuditLogRepository extends MongoRepository<AccountAuditLog, String> {

    Page<AccountAuditLog> findByTenantIdAndAccountIdOrderByTimestampDesc(
            String tenantId,
            String accountId,
            Pageable pageable
    );
    Page<AccountAuditLog> findByTenantIdAndAccountCodeOrderByTimestampDesc(
            String tenantId,
            String accountCode,
            Pageable pageable
    );
    Optional<AccountAuditLog> findByTenantIdAndAccountIdAndAccountVersion(
            String tenantId,
            String accountId,
            Long accountVersion
    );
    Page<AccountAuditLog> findByTenantIdAndPerformedByOrderByTimestampDesc(
            String tenantId,
            String performedBy,
            Pageable pageable
    );
    Page<AccountAuditLog> findByTenantIdAndActionOrderByTimestampDesc(
            String tenantId,
            AccountAuditLog.AuditAction action,
            Pageable pageable
    );
    Page<AccountAuditLog> findByTenantIdAndTimestampBetweenOrderByTimestampDesc(
            String tenantId,
            Instant from,
            Instant to,
            Pageable pageable
    );
    List<AccountAuditLog> findByTenantIdAndAccountIdAndTimestampBetweenOrderByTimestampAsc(
            String tenantId,
            String accountId,
            Instant from,
            Instant to
    );
}