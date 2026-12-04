package com.ledger_core.ledger_core.v2.tenants.infrastructure;

import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.domain.TenantStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Persistence for organizations.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public interface TenantRepository extends MongoRepository<Tenant, String> {

    Page<Tenant> findByStatus(TenantStatus status, Pageable pageable);

    Page<Tenant> findByNameContainingIgnoreCaseOrIdContainingIgnoreCase(String name, String id, Pageable pageable);
}
