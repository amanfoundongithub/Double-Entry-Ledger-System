package com.ledger_core.ledger_core.v2.audit.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * An immutable record of a security-relevant event such as a login, a role
 * change or an organization suspension.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Document(collection = "security_audit_v2")
@CompoundIndexes({
        @CompoundIndex(name = "idx_sec_audit_tenant_time", def = "{'tenantId': 1, 'timestamp': -1}"),
        @CompoundIndex(name = "idx_sec_audit_tenant_action_time", def = "{'tenantId': 1, 'action': 1, 'timestamp': -1}")
})
public class SecurityAuditEvent {

    /** The kinds of events that are recorded. */
    public enum Action {
        LOGIN_SUCCEEDED,
        LOGIN_FAILED,
        ACCOUNT_LOCKED,
        PASSWORD_CHANGED,
        PASSWORD_RESET,
        TENANT_CREATED,
        TENANT_UPDATED,
        TENANT_SUSPENDED,
        TENANT_ACTIVATED,
        USER_CREATED,
        USER_UPDATED,
        USER_ROLES_CHANGED,
        USER_DISABLED,
        USER_ENABLED,
        USER_UNLOCKED,
        ACCESS_DENIED
    }

    @Id
    private String id;

    private String tenantId;
    private Action action;
    private String actor;
    private String targetType;
    private String targetId;
    private String detail;
    private String correlationId;
    private Instant timestamp;

    protected SecurityAuditEvent() {
    }

    /**
     * Creates an audit event.
     *
     * @param tenantId      The organization the event belongs to.
     * @param action        What happened.
     * @param actor         Who did it (an email, or the attempted login).
     * @param targetType    The kind of record affected, if any.
     * @param targetId      The identifier of the record affected, if any.
     * @param detail        Free-form detail.
     * @param correlationId The request correlation identifier, if any.
     * @param timestamp     When it happened.
     */
    public SecurityAuditEvent(
            String tenantId, Action action, String actor, String targetType,
            String targetId, String detail, String correlationId, Instant timestamp) {
        this.tenantId = tenantId;
        this.action = action;
        this.actor = actor;
        this.targetType = targetType;
        this.targetId = targetId;
        this.detail = detail;
        this.correlationId = correlationId;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Action getAction() { return action; }
    public String getActor() { return actor; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getDetail() { return detail; }
    public String getCorrelationId() { return correlationId; }
    public Instant getTimestamp() { return timestamp; }
}
