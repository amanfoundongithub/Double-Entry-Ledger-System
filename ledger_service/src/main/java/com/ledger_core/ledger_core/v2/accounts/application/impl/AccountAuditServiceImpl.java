package com.ledger_core.ledger_core.v2.accounts.application.impl;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ledger_core.ledger_core.v2.accounts.application.AccountAuditService;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog.AuditAction;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountAuditLogRepositoryV2;

@Service 
public class AccountAuditServiceImpl implements AccountAuditService {

    private final AccountAuditLogRepositoryV2 auditLogRepository;

    public AccountAuditServiceImpl(AccountAuditLogRepositoryV2 auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    @Override
    public void record(Account account, AuditAction action, String performedBy, String reason, Instant timestamp) {
        Objects.requireNonNull(account, "account cannot be null");
        AccountAuditLog log = AccountAuditLog.record(account, action, performedBy, reason, timestamp);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getAccountHistory(String tenantId, String accountId, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndAccountIdOrderByTimestampDesc(tenantId, accountId, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getAccountHistoryByCode(String tenantId, String accountCode, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndAccountCodeOrderByTimestampDesc(tenantId, accountCode, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<AccountAuditLog> getAccountVersion(String tenantId, String accountId, Long accountVersion) {
        return auditLogRepository.findByTenantIdAndAccountIdAndAccountVersion(tenantId, accountId, accountVersion);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryByActor(String tenantId, String performedBy, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndPerformedByOrderByTimestampDesc(tenantId, performedBy, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryByAction(String tenantId, AuditAction action, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndActionOrderByTimestampDesc(tenantId, action, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryBetween(String tenantId, Instant from, Instant to, Pageable pageable) {
        return auditLogRepository.findByTenantIdAndTimestampBetweenOrderByTimestampDesc(tenantId, from, to, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public List<AccountAuditLog> getAccountHistoryBetween(String tenantId, String accountId, Instant from, Instant to) {
        return auditLogRepository.findByTenantIdAndAccountIdAndTimestampBetweenOrderByTimestampAsc(tenantId, accountId, from, to);
    }
    
}
