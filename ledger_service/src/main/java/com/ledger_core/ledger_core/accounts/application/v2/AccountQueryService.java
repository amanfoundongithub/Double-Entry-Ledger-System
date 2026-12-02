package com.ledger_core.ledger_core.accounts.application.v2;

import com.ledger_core.ledger_core.accounts.api.v2.AccountResponse;
import com.ledger_core.ledger_core.accounts.api.v2.AccountTreeNode;
import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface AccountQueryService {

    AccountResponse getById(String tenantId, String id);

    AccountResponse getByCode(String tenantId, String code);

    Map<String, Account> resolveAccountsByCodes(String tenantId, Collection<String> codes);

    Page<AccountResponse> listAccounts(String tenantId, AccountType type, Boolean activeOnly, Pageable pageable);

    List<AccountTreeNode> getChartOfAccountsTree(String tenantId);
}
