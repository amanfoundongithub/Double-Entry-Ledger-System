package com.ledger_core.ledger_core.v2.accounts.application;

import com.ledger_core.ledger_core.accounts.api.v2.AccountResponse;
import com.ledger_core.ledger_core.accounts.api.v2.AccountTreeNode;
import com.ledger_core.ledger_core.v2.accounts.domain.Account;
import com.ledger_core.ledger_core.v2.accounts.domain.AccountType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Defines account lookup and listing operations for version 2 accounts.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public interface AccountQueryService {

    /**
     * Retrieves an account by its identifier within a tenant.
     *
     * @param tenantId The owning tenant.
     * @param id The account identifier.
     * @return The matching account response.
     */
    AccountResponse getById(String tenantId, String id);

    /**
     * Retrieves an account by its code within a tenant.
     *
     * @param tenantId The owning tenant.
     * @param code The account code.
     * @return The matching account response.
     */
    AccountResponse getByCode(String tenantId, String code);

    /**
     * Resolves multiple accounts by code for a tenant.
     *
     * @param tenantId The owning tenant.
     * @param codes The account codes to resolve.
     * @return The matching accounts keyed by code.
     */
    Map<String, Account> resolveAccountsByCodes(String tenantId, Collection<String> codes);

    /**
     * Lists accounts with optional type and active-status filters.
     *
     * @param tenantId The owning tenant.
     * @param type The optional account type filter.
     * @param activeOnly Whether to include only active accounts.
     * @param pageable The page and sort configuration.
     * @return A page of matching account responses.
     */
    Page<AccountResponse> listAccounts(String tenantId, AccountType type, Boolean activeOnly, Pageable pageable);

    /**
     * Retrieves the active chart of accounts as a hierarchy.
     *
     * @param tenantId The owning tenant.
     * @return The root account nodes and their descendants.
     */
    List<AccountTreeNode> getChartOfAccountsTree(String tenantId);
}
