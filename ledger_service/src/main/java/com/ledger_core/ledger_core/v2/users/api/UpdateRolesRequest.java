package com.ledger_core.ledger_core.v2.users.api;

import com.ledger_core.ledger_core.v2.security.Role;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

/**
 * Request to replace the roles of a user.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record UpdateRolesRequest(
        @NotEmpty(message = "At least one role is required")
        Set<Role> roles
) {
}
