package com.ledger_core.ledger_core.v2.users.application;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.PasswordService;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.api.CreateUserRequest;
import com.ledger_core.ledger_core.v2.users.api.RoleResponse;
import com.ledger_core.ledger_core.v2.users.api.UserCredentialResponse;
import com.ledger_core.ledger_core.v2.users.api.UserResponse;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.domain.UserStatus;
import com.ledger_core.ledger_core.v2.users.infrastructure.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Manages the users of an organization and enforces the role-assignment rules:
 * roles must fit the organization type, callers cannot grant permissions they
 * do not hold, and an organization always keeps one active administrator.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Service
public class UserService {

    private static final String USER = "USER";

    private final UserRepository users;
    private final TenantRepository tenants;
    private final PasswordService passwords;
    private final SecurityAuditService audit;
    private final MongoTemplate mongoTemplate;
    private final Clock clock;

    public UserService(
            UserRepository users, TenantRepository tenants, PasswordService passwords,
            SecurityAuditService audit, MongoTemplate mongoTemplate, Clock clock) {
        this.users = users;
        this.tenants = tenants;
        this.passwords = passwords;
        this.audit = audit;
        this.mongoTemplate = mongoTemplate;
        this.clock = clock;
    }

    /**
     * Creates a user in an organization on behalf of a caller.
     *
     * @param tenantId The organization.
     * @param caller   The user creating the account.
     * @param request  The creation request.
     * @return The user and the generated temporary password, if any.
     */
    public UserCredentialResponse create(String tenantId, AuthenticatedPrincipal caller, CreateUserRequest request) {
        Tenant tenant = requireTenant(tenantId);
        assertAssignable(caller, tenant, request.roles());
        return createUser(tenant, request.email(), request.displayName(), request.roles(),
                request.password(), true, caller.email());
    }

    /**
     * Creates a user without a caller check; used for bootstrapping and for the
     * first administrator of a new organization.
     *
     * @param tenant             The organization.
     * @param email              The login email.
     * @param displayName        The display name.
     * @param roles              The roles to grant.
     * @param password           The password, or null to generate a temporary one.
     * @param mustChangePassword Whether the password must be replaced at first login.
     * @param actor              The creator.
     * @return The user and the generated temporary password, if any.
     */
    public UserCredentialResponse createUser(
            Tenant tenant, String email, String displayName, Set<Role> roles,
            String password, boolean mustChangePassword, String actor) {
        String normalizedEmail = User.normalizeEmail(email);
        if (users.existsByTenantIdAndEmail(tenant.getId(), normalizedEmail)) {
            throw ApiException.conflict("A user with this email already exists in the organization");
        }
        boolean generated = password == null || password.isBlank();
        String rawPassword = generated ? passwords.generateTemporaryPassword() : password;
        Instant now = clock.instant();
        User user = users.save(User.create(
                tenant.getId(), normalizedEmail, displayName, passwords.hash(rawPassword), roles,
                generated || mustChangePassword, actor, now));
        audit.record(tenant.getId(), Action.USER_CREATED, actor, USER, user.getId(),
                "email=" + user.getEmail() + " roles=" + sorted(user.getRoles()));
        return new UserCredentialResponse(UserResponse.from(user, now), generated ? rawPassword : null);
    }

    /**
     * Lists users of an organization.
     *
     * @param tenantId The organization.
     * @param query    An optional text filter on email and display name.
     * @param status   An optional status filter.
     * @param role     An optional role filter.
     * @param pageable The page and sort configuration.
     * @return A page of users.
     */
    public Page<UserResponse> list(String tenantId, String query, UserStatus status, Role role, Pageable pageable) {
        Criteria criteria = Criteria.where("tenantId").is(tenantId);
        if (status != null) {
            criteria.and("status").is(status);
        }
        if (role != null) {
            criteria.and("roles").is(role);
        }
        if (query != null && !query.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(query.trim()), Pattern.CASE_INSENSITIVE);
            criteria.orOperator(Criteria.where("email").regex(pattern), Criteria.where("displayName").regex(pattern));
        }
        Query mongoQuery = new Query(criteria).with(pageable);
        List<User> content = mongoTemplate.find(mongoQuery, User.class);
        Instant now = clock.instant();
        Page<User> page = PageableExecutionUtils.getPage(content, pageable,
                () -> mongoTemplate.count(Query.of(mongoQuery).limit(-1).skip(-1), User.class));
        return page.map(user -> UserResponse.from(user, now));
    }

    /**
     * Retrieves a user.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @return The user.
     */
    public UserResponse get(String tenantId, String id) {
        return UserResponse.from(require(tenantId, id), clock.instant());
    }

    /**
     * Updates a user's display name.
     *
     * @param tenantId    The organization.
     * @param id          The user identifier.
     * @param displayName The new display name.
     * @param caller      The user making the change.
     * @return The updated user.
     */
    public UserResponse updateProfile(String tenantId, String id, String displayName, AuthenticatedPrincipal caller) {
        User user = require(tenantId, id);
        Instant now = clock.instant();
        user.updateProfile(displayName, caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.USER_UPDATED, caller.email(), USER, id, "displayName=" + user.getDisplayName());
        return UserResponse.from(user, now);
    }

    /**
     * Replaces the roles of a user.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @param roles    The new roles.
     * @param caller   The user making the change.
     * @return The updated user.
     */
    public UserResponse replaceRoles(String tenantId, String id, Set<Role> roles, AuthenticatedPrincipal caller) {
        Tenant tenant = requireTenant(tenantId);
        User user = require(tenantId, id);
        assertAssignable(caller, tenant, roles);
        Role admin = Role.administratorOf(tenant.isSystem());
        if (user.hasRole(admin) && !roles.contains(admin)) {
            ensureAnotherAdministrator(user, admin);
        }
        Set<Role> previous = user.getRoles();
        Instant now = clock.instant();
        user.replaceRoles(roles, caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.USER_ROLES_CHANGED, caller.email(), USER, id,
                "from=" + sorted(previous) + " to=" + sorted(user.getRoles()));
        return UserResponse.from(user, now);
    }

    /**
     * Disables a user and invalidates their sessions.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @param caller   The user making the change.
     * @return The updated user.
     */
    public UserResponse disable(String tenantId, String id, AuthenticatedPrincipal caller) {
        User user = require(tenantId, id);
        if (user.getId().equals(caller.userId())) {
            throw ApiException.conflict("You cannot disable your own account");
        }
        Role admin = Role.administratorOf(requireTenant(tenantId).isSystem());
        if (user.isActive() && user.hasRole(admin)) {
            ensureAnotherAdministrator(user, admin);
        }
        Instant now = clock.instant();
        user.disable(caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.USER_DISABLED, caller.email(), USER, id, "email=" + user.getEmail());
        return UserResponse.from(user, now);
    }

    /**
     * Re-enables a disabled user.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @param caller   The user making the change.
     * @return The updated user.
     */
    public UserResponse enable(String tenantId, String id, AuthenticatedPrincipal caller) {
        User user = require(tenantId, id);
        Instant now = clock.instant();
        user.enable(caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.USER_ENABLED, caller.email(), USER, id, "email=" + user.getEmail());
        return UserResponse.from(user, now);
    }

    /**
     * Clears a login lockout.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @param caller   The user making the change.
     * @return The updated user.
     */
    public UserResponse unlock(String tenantId, String id, AuthenticatedPrincipal caller) {
        User user = require(tenantId, id);
        Instant now = clock.instant();
        user.unlock(caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.USER_UNLOCKED, caller.email(), USER, id, "email=" + user.getEmail());
        return UserResponse.from(user, now);
    }

    /**
     * Replaces a user's password with a generated temporary one.
     *
     * @param tenantId The organization.
     * @param id       The user identifier.
     * @param caller   The user making the change.
     * @return The user and the temporary password, shown once.
     */
    public UserCredentialResponse resetPassword(String tenantId, String id, AuthenticatedPrincipal caller) {
        User user = require(tenantId, id);
        String temporary = passwords.generateTemporaryPassword();
        Instant now = clock.instant();
        user.changePassword(passwords.hash(temporary), true, caller.email(), now);
        users.save(user);
        audit.record(tenantId, Action.PASSWORD_RESET, caller.email(), USER, id, "email=" + user.getEmail());
        return new UserCredentialResponse(UserResponse.from(user, now), temporary);
    }

    /**
     * Describes the built-in roles that can exist in an organization.
     *
     * @param tenantId The organization.
     * @param caller   The calling user.
     * @return The role catalog with per-role assignability for the caller.
     */
    public List<RoleResponse> roleCatalog(String tenantId, AuthenticatedPrincipal caller) {
        Tenant tenant = requireTenant(tenantId);
        List<RoleResponse> result = new ArrayList<>();
        for (Role role : Role.values()) {
            result.add(new RoleResponse(
                    role, role.label(), role.description(), role.isPlatformRole(),
                    role.permissions(), canAssign(caller, tenant, role)));
        }
        return result;
    }

    private void assertAssignable(AuthenticatedPrincipal caller, Tenant tenant, Set<Role> roles) {
        for (Role role : roles) {
            if (role.isPlatformRole() != tenant.isSystem()) {
                throw new IllegalArgumentException(
                        "Role " + role + " cannot be assigned in organization '" + tenant.getId() + "'");
            }
            if (!canAssign(caller, tenant, role)) {
                throw ApiException.forbidden("You cannot grant role " + role + " because it includes permissions you do not hold");
            }
        }
    }

    private boolean canAssign(AuthenticatedPrincipal caller, Tenant tenant, Role role) {
        if (role.isPlatformRole() != tenant.isSystem()) {
            return false;
        }
        return caller.isPlatformOperator() || caller.permissions().containsAll(role.permissions());
    }

    private void ensureAnotherAdministrator(User target, Role admin) {
        long activeAdmins = users.countByTenantIdAndRolesContainingAndStatus(
                target.getTenantId(), admin, UserStatus.ACTIVE);
        if (target.isActive() && activeAdmins <= 1) {
            throw ApiException.conflict("An organization must keep at least one active administrator");
        }
    }

    private Tenant requireTenant(String tenantId) {
        return tenants.findById(tenantId)
                .orElseThrow(() -> ApiException.notFound("Organization not found: " + tenantId));
    }

    private User require(String tenantId, String id) {
        return users.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> ApiException.notFound("User not found: " + id));
    }

    private static List<String> sorted(Set<Role> roles) {
        return roles.stream().map(Enum::name).sorted().toList();
    }
}
