package com.ledger_core.ledger_core.v2.tenants.domain;

/**
 * Lifecycle state of an organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public enum TenantStatus {
    /** Users can sign in and use the ledger. */
    ACTIVE,
    /** Sign-in and all ledger access is blocked; data is retained. */
    SUSPENDED
}
