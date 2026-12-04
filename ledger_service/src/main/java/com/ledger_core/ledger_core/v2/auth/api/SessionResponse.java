package com.ledger_core.ledger_core.v2.auth.api;

import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.tenants.api.TenantResponse;
import com.ledger_core.ledger_core.v2.users.api.UserResponse;

import java.util.Set;

/**
 * Who the caller is, which organization they belong to, and what they may do.
 *
 * @param user        The signed-in user.
 * @param tenant      The user's organization.
 * @param roles       The user's roles.
 * @param permissions The user's effective permissions.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record SessionResponse(
        UserResponse user,
        TenantResponse tenant,
        Set<Role> roles,
        Set<Permission> permissions
) {
}
