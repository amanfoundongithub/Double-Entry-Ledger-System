package com.ledger_core.ledger_core.accounts.infrastructure.v2;

import com.ledger_core.ledger_core.accounts.domain.v2.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AccountRepositoryV2 extends MongoRepository<Account, String> {


    Optional<Account> findByIdAndTenantId(String id, String tenantId);
    Optional<Account> findByTenantIdAndCode(String tenantId, String code);
    List<Account>     findByTenantIdAndCodeIn(String tenantId, Collection<String> codes);
    List<Account>     findByTenantIdAndIdIn(String tenantId, Collection<String> ids);
    List<Account>     findByTenantIdAndParentIdOrderByCodeAsc(String tenantId, String parentId);
    List<Account>     findByTenantIdAndParentIdIsNullOrderByCodeAsc(String tenantId);
    Optional<Account> findByTenantIdAndCodeAndActiveTrueAndAllowDirectPostingTrue(String tenantId, String code);
    List<Account>     findByTenantIdAndActiveTrueAndAllowDirectPostingTrueOrderByCodeAsc(String tenantId);
    List<Account>     findByTenantIdAndTypeOrderByCodeAsc(String tenantId, AccountType type);
    List<Account>     findByTenantIdAndTypeAndActiveTrueOrderByCodeAsc(String tenantId, AccountType type);
    List<Account>     findByTenantIdAndCashEquivalentTrueAndActiveTrue(String tenantId);
    Page<Account>     findByTenantId(String tenantId, Pageable pageable);
    Page<Account>     findByTenantIdAndActive(String tenantId, boolean active, Pageable pageable);
    Page<Account>     findByTenantIdAndType(String tenantId, AccountType type, Pageable pageable);
    Page<Account>     findByTenantIdAndTypeAndActive(String tenantId, AccountType type, boolean active, Pageable pageable);
    List<Account>     findByTenantIdAndActiveTrueOrderByCodeAsc(String tenantId);
    boolean           existsByTenantIdAndCode(String tenantId, String code);
    boolean           existsByTenantIdAndParentId(String tenantId, String parentId);

}