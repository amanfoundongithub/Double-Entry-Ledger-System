package com.ledger_core.ledger_core.accounts.application.v2.impl;

import com.ledger_core.ledger_core.accounts.api.v2.AccountResponse;
import com.ledger_core.ledger_core.accounts.api.v2.AccountTreeNode;
import com.ledger_core.ledger_core.accounts.application.v2.AccountQueryService;
import com.ledger_core.ledger_core.accounts.domain.v2.Account;
import com.ledger_core.ledger_core.accounts.domain.v2.AccountType;
import com.ledger_core.ledger_core.accounts.infrastructure.v2.AccountRepositoryV2;
import com.ledger_core.ledger_core.shared.exceptions.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AccountQueryServiceImpl implements AccountQueryService {

    private static final Logger log = LoggerFactory.getLogger(AccountQueryServiceImpl.class);

    private final AccountRepositoryV2 accountRepository;

    public AccountQueryServiceImpl(AccountRepositoryV2 accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public AccountResponse getById(String tenantId, String id) {
        log.debug("Looking up account by id for tenantId={} accountId={}", tenantId, id);
        Account account = accountRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new DomainException("Account not found with id: " + id));
        return AccountResponse.from(account);
    }

    @Override
    public AccountResponse getByCode(String tenantId, String code) {
        log.debug("Looking up account by code for tenantId={} accountCode={}", tenantId, code);
        Account account = accountRepository.findByTenantIdAndCode(tenantId, code.trim().toUpperCase())
                .orElseThrow(() -> new DomainException("Account not found with code: " + code));
        return AccountResponse.from(account);
    }

    @Override
    public Map<String, Account> resolveAccountsByCodes(String tenantId, Collection<String> codes) {
        List<Account> accounts = accountRepository.findByTenantIdAndCodeIn(tenantId, codes);
        log.debug("Resolved {} accounts for tenantId={} from {} codes",
                accounts.size(), tenantId, codes.size());
        return accounts.stream().collect(Collectors.toMap(Account::getCode, account -> account));
    }

    @Override
    public Page<AccountResponse> listAccounts(
            String tenantId,
            AccountType type,
            Boolean activeOnly,
            Pageable pageable
    ) {
        Page<Account> page;
        if (type != null && Boolean.TRUE.equals(activeOnly)) {
            page = accountRepository.findByTenantIdAndTypeAndActive(
                    tenantId, type, true, pageable);
        } else if (type != null) {
            page = accountRepository.findByTenantIdAndType(tenantId, type, pageable);
        } else if (Boolean.TRUE.equals(activeOnly)) {
            page = accountRepository.findByTenantIdAndActive(tenantId, true, pageable);
        } else {
            page = accountRepository.findByTenantId(tenantId, pageable);
        }
        log.debug("Listed {} accounts for tenantId={} type={} activeOnly={}",
                page.getNumberOfElements(), tenantId, type, activeOnly);
        return page.map(AccountResponse::from);
    }

    @Override
    public List<AccountTreeNode> getChartOfAccountsTree(String tenantId) {
        List<Account> allAccounts = accountRepository.findByTenantIdAndActiveTrueOrderByCodeAsc(tenantId);
        log.debug("Building chart of accounts tree for tenantId={} accountCount={}",
                tenantId, allAccounts.size());

        Map<String, List<Account>> groupedByParent = allAccounts.stream()
                .filter(account -> account.getParentId() != null)
                .collect(Collectors.groupingBy(Account::getParentId));

        return allAccounts.stream()
                .filter(account -> account.getParentId() == null)
                .map(root -> buildNode(root, groupedByParent))
                .toList();
    }

    private AccountTreeNode buildNode(Account account, Map<String, List<Account>> groupedByParent) {
        List<AccountTreeNode> children = groupedByParent.getOrDefault(account.getId(), List.of()).stream()
                .map(child -> buildNode(child, groupedByParent))
                .toList();
        return new AccountTreeNode(AccountResponse.from(account), children);
    }
}
