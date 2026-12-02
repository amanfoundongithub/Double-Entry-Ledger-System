package com.ledger_core.ledger_core.accounts.application.v2;

import com.ledger_core.ledger_core.accounts.api.v2.AccountResponse;
import com.ledger_core.ledger_core.accounts.api.v2.CreateAccountCommand;
import com.ledger_core.ledger_core.accounts.api.v2.UpdateAccountCommand;

public interface AccountCommandService {

    AccountResponse createAccount(CreateAccountCommand command);

    AccountResponse updateAccount(UpdateAccountCommand command);

    AccountResponse deactivateAccount(String tenantId, String accountId, String actor, String reason);

    AccountResponse activateAccount(String tenantId, String accountId, String actor, String reason);
}
