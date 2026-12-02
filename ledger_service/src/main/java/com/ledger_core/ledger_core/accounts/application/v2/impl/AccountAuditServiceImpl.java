package com.ledger_core.ledger_core.accounts.application.v2.impl;

import java.time.Instant;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ledger_core.ledger_core.accounts.application.v2.AccountAuditService;
import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountAuditLog;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountAuditLog.AuditAction;
import com.ledger_core.ledger_core.accounts.infrastructure.v2.AccountAuditLogRepository;

@Service 
public class AccountAuditServiceImpl implements AccountAuditService {

    private final AccountAuditLogRepository auditLogRepository;

    public AccountAuditServiceImpl(AccountAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            Account account,
            AuditAction action,
            String performedBy,
            String reason,
            Instant timestamp
    ) {
        Objects.requireNonNull(account, "account cannot be null");
        AccountAuditLog log = AccountAuditLog.record(account, action, performedBy, reason, timestamp);
        auditLogRepository.save(log);
    }
    
}
