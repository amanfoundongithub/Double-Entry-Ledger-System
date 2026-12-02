package com.ledger_core.ledger_core.v2.accounts.application;

import com.ledger_core.ledger_core.v2.accounts.api.AccountResponse;
import com.ledger_core.ledger_core.v2.accounts.api.CreateAccountCommand;
import com.ledger_core.ledger_core.v2.accounts.api.UpdateAccountCommand;

/**
 * Defines account mutation operations for version 2 accounts.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public interface AccountCommandService {

    /**
     * Creates an account.
     *
     * @param command The account creation data.
     * @return The created account.
     */
    AccountResponse createAccount(CreateAccountCommand command);

    /**
     * Updates account details.
     *
     * @param command The account update data.
     * @return The updated account.
     */
    AccountResponse updateAccount(UpdateAccountCommand command);

    /**
     * Deactivates an account.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param actor The actor making the change.
     * @param reason The reason for deactivation.
     * @return The deactivated account.
     */
    AccountResponse deactivateAccount(String tenantId, String accountId, String actor, String reason);

    /**
     * Activates an account.
     *
     * @param tenantId The owning tenant.
     * @param accountId The account identifier.
     * @param actor The actor making the change.
     * @param reason The reason for activation.
     * @return The activated account.
     */
    AccountResponse activateAccount(String tenantId, String accountId, String actor, String reason);
}
