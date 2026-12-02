package com.ledger_core.ledger_core.accounts.application.v2;

import java.time.Instant;

import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountAuditLog.AuditAction;

public interface AccountAuditService {

    public void record(
        Account account, 
        AuditAction action, 
        String performedBy, 
        String reason,
        Instant timestamp);
        
}
