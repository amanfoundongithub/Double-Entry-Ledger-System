package com.ledger_core.ledger_core.v2.accounts.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountAuditLog.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Records audit events
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public interface AccountAuditService {

    /**
     * Records an action performed on an account.
     *
     * @param account The account affected by the action.
     * @param action The action performed.
     * @param performedBy The actor who performed the action.
     * @param reason The reason for the action.
     * @param timestamp The time when the action occurred.
     */
    void record(Account account, AuditAction action, String performedBy, String reason, Instant timestamp);

    /**
     * Retrieves an account's audit history in reverse chronological order.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param pageable The page and sort configuration.
     * @return The matching audit records.
     */
    Page<AccountAuditLog> getAccountHistory(String tenantId, String accountId, Pageable pageable);

    /**
     * Retrieves an account's audit history by its code in reverse chronological order.
     *
     * @param tenantId The owning tenant.
     * @param accountCode The account code.
     * @param pageable The page and sort configuration.
     * @return The matching audit records.
     */
    Page<AccountAuditLog> getAccountHistoryByCode(String tenantId, String accountCode, Pageable pageable);

    /**
     * Retrieves a specific account version's audit record.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param accountVersion The account version.
     * @return The matching audit record, if present.
     */
    Optional<AccountAuditLog> getAccountVersion(String tenantId, String accountId, Long accountVersion);

    /**
     * Retrieves audit records made by an actor in reverse chronological order.
     *
     * @param tenantId The owning tenant.
     * @param performedBy The actor identifier.
     * @param pageable The page and sort configuration.
     * @return The matching audit records.
     */
    Page<AccountAuditLog> getHistoryByActor(String tenantId, String performedBy, Pageable pageable);

    /**
     * Retrieves audit records for an action in reverse chronological order.
     *
     * @param tenantId The owning tenant.
     * @param action The audited action.
     * @param pageable The page and sort configuration.
     * @return The matching audit records.
     */
    Page<AccountAuditLog> getHistoryByAction(String tenantId, AuditAction action, Pageable pageable);

    /**
     * Retrieves tenant audit records within a time range in reverse chronological order.
     *
     * @param tenantId The owning tenant.
     * @param from The start of the time range.
     * @param to The end of the time range.
     * @param pageable The page and sort configuration.
     * @return The matching audit records.
     */
    Page<AccountAuditLog> getHistoryBetween(String tenantId, Instant from, Instant to, Pageable pageable);

    /**
     * Retrieves one account's audit history within a time range in chronological order.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param from The start of the time range.
     * @param to The end of the time range.
     * @return The matching audit records.
     */
    List<AccountAuditLog> getAccountHistoryBetween(String tenantId, String accountId, Instant from, Instant to);
}
