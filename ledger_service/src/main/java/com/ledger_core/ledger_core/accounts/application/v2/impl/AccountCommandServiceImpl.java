package com.ledger_core.ledger_core.accounts.application.v2.impl;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ledger_core.ledger_core.accounts.api.v2.AccountResponse;
import com.ledger_core.ledger_core.accounts.api.v2.CreateAccountCommand;
import com.ledger_core.ledger_core.accounts.api.v2.UpdateAccountCommand;
import com.ledger_core.ledger_core.accounts.application.v2.AccountAuditService;
import com.ledger_core.ledger_core.accounts.application.v2.AccountCommandService;
import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountAuditLog.AuditAction;
import com.ledger_core.ledger_core.accounts.infrastructure.v2.AccountRepositoryV2;
import com.ledger_core.ledger_core.shared.exceptions.DomainException;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
public class AccountCommandServiceImpl implements AccountCommandService {

    private final AccountRepositoryV2 accountRepository;
    private final AccountAuditService auditService;
    private final Clock clock;

    public AccountCommandServiceImpl(
            AccountRepositoryV2 accountRepository,
            AccountAuditService auditService,
            Clock clock
    ) {
        this.accountRepository = accountRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    @Override
    public AccountResponse createAccount(CreateAccountCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        String tenantId = command.tenantId();
        String normalizedCode = command.code().trim().toUpperCase();

        if (accountRepository.existsByTenantIdAndCode(tenantId, normalizedCode)) {
            throw new DomainException("Account code already exists for tenant: " + normalizedCode);
        }

        // Validate parent account if specified
        if (command.parentId() != null && !command.parentId().isBlank()) {
            Account parent = accountRepository.findByIdAndTenantId(command.parentId(), tenantId)
                    .orElseThrow(() -> new DomainException("Parent account not found: " + command.parentId()));

            if (parent.getType() != command.type()) {
                throw new DomainException(
                        "Child account type (" + command.type() + ") must match parent type (" + parent.getType() + ")"
                );
            }
        }

        Instant now = Instant.now(clock);
        Account account = Account.create(
                tenantId,
                normalizedCode,
                command.name(),
                command.type(),
                command.normalSide(),
                command.cashFlowCategory(),
                command.cashEquivalent(),
                command.contra(),
                command.currency(),
                command.description(),
                command.parentId(),
                command.allowDirectPosting(),
                command.systemAccount(),
                command.metadata(),
                command.actor(),
                command.auditReason(),
                now
        );

        Account saved = accountRepository.save(account);
        auditService.record(saved, AuditAction.CREATED, command.actor(), command.auditReason(), now);

        return AccountResponse.from(saved);
    }

    @Transactional
    @Override
    public AccountResponse updateAccount(UpdateAccountCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        Account account = accountRepository.findByIdAndTenantId(command.accountId(), command.tenantId())
                .orElseThrow(() -> new DomainException("Account not found with id: " + command.accountId()));

        Instant now = Instant.now(clock);
        account.updateDetails(
                command.name(),
                command.description(),
                command.cashFlowCategory(),
                command.cashEquivalent(),
                command.allowDirectPosting(),
                command.metadata(),
                command.actor(),
                command.auditReason(),
                now
        );

        Account saved = accountRepository.save(account);
        auditService.record(saved, AuditAction.UPDATED, command.actor(), command.auditReason(), now);

        return AccountResponse.from(saved);
    }

    @Transactional
    @Override
    public AccountResponse deactivateAccount(String tenantId, String accountId, String actor, String reason) {
        Account account = accountRepository.findByIdAndTenantId(accountId, tenantId)
                .orElseThrow(() -> new DomainException("Account not found with id: " + accountId));

        if (!account.isActive()) {
            return AccountResponse.from(account);
        }

        // Structural Invariant: Do not deactivate an account if it has active child accounts
        boolean hasChildren = accountRepository.existsByTenantIdAndParentId(tenantId, accountId);
        if (hasChildren) {
            throw new DomainException("Cannot deactivate account with existing child accounts: " + account.getCode());
        }

        Instant now = Instant.now(clock);
        account.deactivate(actor, reason, now);

        Account saved = accountRepository.save(account);
        auditService.record(saved, AuditAction.DEACTIVATED, actor, reason, now);

        return AccountResponse.from(saved);
    }

    @Transactional
    @Override
    public AccountResponse activateAccount(String tenantId, String accountId, String actor, String reason) {
        Account account = accountRepository.findByIdAndTenantId(accountId, tenantId)
                .orElseThrow(() -> new DomainException("Account not found with id: " + accountId));

        if (account.isActive()) {
            return AccountResponse.from(account);
        }

        Instant now = Instant.now(clock);
        account.activate(actor, reason, now);

        Account saved = accountRepository.save(account);
        auditService.record(saved, AuditAction.ACTIVATED, actor, reason, now);

        return AccountResponse.from(saved);
    }
}