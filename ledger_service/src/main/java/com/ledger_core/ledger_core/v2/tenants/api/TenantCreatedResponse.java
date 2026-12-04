package com.ledger_core.ledger_core.v2.tenants.api;

import com.ledger_core.ledger_core.v2.users.api.UserResponse;

/**
 * A newly created organization with its first administrator.
 *
 * @param tenant            The organization.
 * @param admin             The first organization administrator.
 * @param temporaryPassword The generated administrator password, shown once, or null.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record TenantCreatedResponse(TenantResponse tenant, UserResponse admin, String temporaryPassword) {
}
