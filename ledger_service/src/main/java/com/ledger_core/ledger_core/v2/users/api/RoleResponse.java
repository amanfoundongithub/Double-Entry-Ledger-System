package com.ledger_core.ledger_core.v2.users.api;

import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.Role;

import java.util.Set;

/**
 * Describes a built-in role for role pickers and permission matrices.
 *
 * @param name         The role identifier.
 * @param label        The display name.
 * @param description  What the role is for.
 * @param platformRole Whether the role belongs to the platform organization only.
 * @param permissions  The permissions it grants.
 * @param assignable   Whether the calling user may grant it in the current organization.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record RoleResponse(
        Role name,
        String label,
        String description,
        boolean platformRole,
        Set<Permission> permissions,
        boolean assignable
) {
}
