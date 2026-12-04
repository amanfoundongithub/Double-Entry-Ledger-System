package com.ledger_core.ledger_core.v2.users.infrastructure;

import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.domain.UserStatus;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

/**
 * Persistence for users, always scoped by tenant.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByIdAndTenantId(String id, String tenantId);

    Optional<User> findByTenantIdAndEmail(String tenantId, String email);

    boolean existsByTenantIdAndEmail(String tenantId, String email);

    boolean existsByRolesContaining(Role role);

    long countByTenantIdAndRolesContainingAndStatus(String tenantId, Role role, UserStatus status);
}
