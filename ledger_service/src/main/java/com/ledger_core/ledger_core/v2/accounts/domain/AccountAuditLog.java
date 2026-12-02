package com.ledger_core.ledger_core.v2.accounts.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;

/**
 * An immutable audit record for a change made to an account. The record
 * captures
 * the action, actor, reason, timestamp, version, and account snapshot.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
@Document(collection = "account_audit_logs")
@CompoundIndexes({
                @CompoundIndex(name = "idx_audit_tenant_account_time", def = "{'tenantId': 1, 'accountId': 1, 'timestamp': -1}"),
                @CompoundIndex(name = "idx_audit_tenant_account_version", def = "{'tenantId': 1, 'accountId': 1, 'accountVersion': 1}", unique = true),
                @CompoundIndex(name = "idx_audit_tenant_actor_time", def = "{'tenantId': 1, 'performedBy': 1, 'timestamp': -1}"),
                @CompoundIndex(name = "idx_audit_tenant_time", def = "{'tenantId': 1, 'timestamp': -1}")
})
public class AccountAuditLog {

        @Id
        private String id;
        private String tenantId;
        private String accountId;
        private String accountCode;
        private AuditAction action;
        private String performedBy;
        private String changeReason;
        private Long accountVersion;
        private Account snapshot;

        @Indexed(expireAfter = "2592000s")
        private Instant timestamp;

        protected AccountAuditLog() {
        }

        /**
         * Records an account audit entry for the supplied account state.
         *
         * @param account      The account affected by the change.
         * @param action       The action performed on the account.
         * @param performedBy  The identifier of the actor who performed the change.
         * @param changeReason The reason for the change.
         * @param now          The time at which the change was performed.
         * @return A populated account audit record.
         */
        public static AccountAuditLog record(
                        Account account,
                        AuditAction action,
                        String performedBy,
                        String changeReason,
                        Instant now) {
                Objects.requireNonNull(account, "account cannot be null");
                AccountAuditLog log = new AccountAuditLog();
                log.tenantId = account.getTenantId();
                log.accountId = account.getId();
                log.accountCode = account.getCode();
                log.action = Objects.requireNonNull(action, "action cannot be null");
                log.performedBy = performedBy;
                log.changeReason = changeReason;
                log.timestamp = Objects.requireNonNull(now, "now cannot be null");
                log.accountVersion = account.getVersion();
                log.snapshot = account;
                return log;
        }

        /**
         * The supported account audit actions.
         */
        public enum AuditAction {
                CREATED,
                UPDATED,
                DEACTIVATED,
                ACTIVATED
        }

        public String getId() {
                return id;
        }

        public String getTenantId() {
                return tenantId;
        }

        public String getAccountId() {
                return accountId;
        }

        public String getAccountCode() {
                return accountCode;
        }

        public AuditAction getAction() {
                return action;
        }

        public String getPerformedBy() {
                return performedBy;
        }

        public String getChangeReason() {
                return changeReason;
        }

        public Instant getTimestamp() {
                return timestamp;
        }

        public Long getAccountVersion() {
                return accountVersion;
        }

        public Account getSnapshot() {
                return snapshot;
        }
}