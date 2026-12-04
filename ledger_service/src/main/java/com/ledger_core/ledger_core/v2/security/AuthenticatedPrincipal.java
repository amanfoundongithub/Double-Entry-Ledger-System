package com.ledger_core.ledger_core.v2.security;

import java.util.Set;

/**
 * The authenticated caller of a request, resolved from the access token and the
 * current state of the user's record.
 *
 * @param userId             The user identifier.
 * @param tenantId           The organization the user belongs to.
 * @param email              The user's login email, used as the audit actor.
 * @param displayName        The user's display name.
 * @param roles              The roles currently held by the user.
 * @param mustChangePassword Whether a temporary password must be replaced first.
 * @param systemTenant       Whether the home organization is the platform organization.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record AuthenticatedPrincipal(
        String userId,
        String tenantId,
        String email,
        String displayName,
        Set<Role> roles,
        boolean mustChangePassword,
        boolean systemTenant
) {

    /**
     * Returns the union of permissions of all held roles.
     *
     * @return The effective permissions.
     */
    public Set<Permission> permissions() {
        return Role.permissionsOf(roles);
    }

    /**
     * Checks whether the caller holds a permission.
     *
     * @param permission The permission to test.
     * @return True when granted.
     */
    public boolean has(Permission permission) {
        return roles.stream().anyMatch(role -> role.permissions().contains(permission));
    }

    /**
     * Checks whether the caller operates at platform level.
     *
     * @return True when the caller may manage organizations.
     */
    public boolean isPlatformOperator() {
        return has(Permission.TENANT_MANAGE);
    }
}
