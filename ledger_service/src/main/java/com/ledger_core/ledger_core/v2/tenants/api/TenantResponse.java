package com.ledger_core.ledger_core.v2.tenants.api;

import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.domain.TenantStatus;

import java.time.Instant;

/**
 * API representation of an organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record TenantResponse(
        String id,
        String name,
        String legalName,
        String contactEmail,
        TenantStatus status,
        String statusReason,
        boolean system,
        Instant createdAt,
        String createdBy,
        Instant updatedAt
) {

    /**
     * Maps a tenant to its API representation.
     *
     * @param tenant The tenant.
     * @return The response.
     */
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(), tenant.getName(), tenant.getLegalName(), tenant.getContactEmail(),
                tenant.getStatus(), tenant.getStatusReason(), tenant.isSystem(),
                tenant.getCreatedAt(), tenant.getCreatedBy(), tenant.getUpdatedAt());
    }
}
