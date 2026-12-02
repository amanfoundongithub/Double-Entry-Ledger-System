package com.ledger_core.ledger_core.v2.accounts.application.impl;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ledger_core.ledger_core.v2.accounts.application.AccountAuditService;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog.AuditAction;
import com.ledger_core.ledger_core.v2.accounts.repository.AccountAuditLogRepositoryV2;

@Service 
public class AccountAuditServiceImpl implements AccountAuditService {

    private static final Logger log = LoggerFactory.getLogger(AccountAuditServiceImpl.class);

    private final AccountAuditLogRepositoryV2 auditLogRepository;

    public AccountAuditServiceImpl(AccountAuditLogRepositoryV2 auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    @Override
    public void record(Account account, AuditAction action, String performedBy, String reason, Instant timestamp) {
        Objects.requireNonNull(account, "account cannot be null");
        AccountAuditLog auditLog = AccountAuditLog.record(account, action, performedBy, reason, timestamp);
        log.debug("Persisting account audit tenantId={} accountId={} action={} version={}",
                auditLog.getTenantId(), auditLog.getAccountId(), auditLog.getAction(), auditLog.getAccountVersion());
        AccountAuditLog saved = auditLogRepository.save(auditLog);
        log.info(
                "Recorded account audit tenantId={} accountId={} action={} version={} auditId={}",
                saved.getTenantId(), saved.getAccountId(), saved.getAction(),
                saved.getAccountVersion(), saved.getId());
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getAccountHistory(String tenantId, String accountId, Pageable pageable) {
        log.debug("Searching account audit history tenantId={} accountId={}", tenantId, accountId);
        return auditLogRepository.findByTenantIdAndAccountIdOrderByTimestampDesc(tenantId, accountId, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getAccountHistoryByCode(String tenantId, String accountCode, Pageable pageable) {
        log.debug("Searching account audit history tenantId={} accountCode={}", tenantId, accountCode);
        return auditLogRepository.findByTenantIdAndAccountCodeOrderByTimestampDesc(tenantId, accountCode, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<AccountAuditLog> getAccountVersion(String tenantId, String accountId, Long accountVersion) {
        log.debug("Searching account audit version tenantId={} accountId={} version={}",
                tenantId, accountId, accountVersion);
        return auditLogRepository.findByTenantIdAndAccountIdAndAccountVersion(tenantId, accountId, accountVersion);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryByActor(String tenantId, String performedBy, Pageable pageable) {
        log.debug("Searching account audit history tenantId={} performedBy={}", tenantId, performedBy);
        return auditLogRepository.findByTenantIdAndPerformedByOrderByTimestampDesc(tenantId, performedBy, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryByAction(String tenantId, AuditAction action, Pageable pageable) {
        log.debug("Searching account audit history tenantId={} action={}", tenantId, action);
        return auditLogRepository.findByTenantIdAndActionOrderByTimestampDesc(tenantId, action, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<AccountAuditLog> getHistoryBetween(String tenantId, Instant from, Instant to, Pageable pageable) {
        log.debug("Searching account audit history tenantId={} from={} to={}", tenantId, from, to);
        return auditLogRepository.findByTenantIdAndTimestampBetweenOrderByTimestampDesc(tenantId, from, to, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public List<AccountAuditLog> getAccountHistoryBetween(String tenantId, String accountId, Instant from, Instant to) {
        log.debug("Searching account audit history tenantId={} accountId={} from={} to={}",
                tenantId, accountId, from, to);
        return auditLogRepository.findByTenantIdAndAccountIdAndTimestampBetweenOrderByTimestampAsc(tenantId, accountId, from, to);
    }
    
}
