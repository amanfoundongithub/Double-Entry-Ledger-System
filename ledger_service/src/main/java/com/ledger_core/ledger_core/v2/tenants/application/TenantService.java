package com.ledger_core.ledger_core.v2.tenants.application;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.tenants.api.CreateTenantRequest;
import com.ledger_core.ledger_core.v2.tenants.api.TenantCreatedResponse;
import com.ledger_core.ledger_core.v2.tenants.api.TenantResponse;
import com.ledger_core.ledger_core.v2.tenants.api.UpdateTenantRequest;
import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.domain.TenantStatus;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.api.UserCredentialResponse;
import com.ledger_core.ledger_core.v2.users.application.UserService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Set;

/**
 * Manages organizations: creation with a first administrator, profile
 * updates, and suspension.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Service
public class TenantService {

    private static final String TENANT = "TENANT";

    private final TenantRepository tenants;
    private final UserService userService;
    private final SecurityAuditService audit;
    private final Clock clock;

    public TenantService(TenantRepository tenants, UserService userService, SecurityAuditService audit, Clock clock) {
        this.tenants = tenants;
        this.userService = userService;
        this.audit = audit;
        this.clock = clock;
    }

    /**
     * Creates an organization and its first administrator.
     *
     * @param request The creation request.
     * @param caller  The platform operator creating it.
     * @return The organization, its administrator and any generated password.
     */
    public TenantCreatedResponse create(CreateTenantRequest request, AuthenticatedPrincipal caller) {
        String id = request.id().trim().toLowerCase();
        if (Tenant.PLATFORM_ID.equals(id) || tenants.existsById(id)) {
            throw ApiException.conflict("Organization ID is already taken: " + id);
        }
        Tenant tenant = tenants.save(Tenant.create(
                id, request.name(), request.legalName(), request.contactEmail(),
                false, caller.email(), clock.instant()));
        UserCredentialResponse admin;
        try {
            admin = userService.createUser(
                    tenant, request.admin().email(), request.admin().displayName(),
                    Set.of(Role.TENANT_ADMIN), request.admin().password(), true, caller.email());
        } catch (RuntimeException e) {
            tenants.delete(tenant);
            throw e;
        }
        audit.record(id, Action.TENANT_CREATED, caller.email(), TENANT, id, "name=" + tenant.getName());
        return new TenantCreatedResponse(TenantResponse.from(tenant), admin.user(), admin.temporaryPassword());
    }

    /**
     * Lists organizations.
     *
     * @param status   An optional status filter.
     * @param query    An optional text filter on name and identifier.
     * @param pageable The page and sort configuration.
     * @return A page of organizations.
     */
    public Page<TenantResponse> list(TenantStatus status, String query, Pageable pageable) {
        Page<Tenant> page;
        if (query != null && !query.isBlank()) {
            page = tenants.findByNameContainingIgnoreCaseOrIdContainingIgnoreCase(query.trim(), query.trim(), pageable);
        } else if (status != null) {
            page = tenants.findByStatus(status, pageable);
        } else {
            page = tenants.findAll(pageable);
        }
        return page.map(TenantResponse::from);
    }

    /**
     * Retrieves an organization.
     *
     * @param id The organization identifier.
     * @return The organization.
     */
    public TenantResponse get(String id) {
        return TenantResponse.from(require(id));
    }

    /**
     * Updates an organization profile.
     *
     * @param id      The organization identifier.
     * @param request The new profile.
     * @param caller  The user making the change.
     * @return The updated organization.
     */
    public TenantResponse update(String id, UpdateTenantRequest request, AuthenticatedPrincipal caller) {
        Tenant tenant = require(id);
        tenant.updateProfile(request.name(), request.legalName(), request.contactEmail(), caller.email(), clock.instant());
        tenants.save(tenant);
        audit.record(id, Action.TENANT_UPDATED, caller.email(), TENANT, id, "name=" + tenant.getName());
        return TenantResponse.from(tenant);
    }

    /**
     * Suspends an organization, blocking all of its users.
     *
     * @param id     The organization identifier.
     * @param reason The reason for the suspension.
     * @param caller The platform operator.
     * @return The updated organization.
     */
    public TenantResponse suspend(String id, String reason, AuthenticatedPrincipal caller) {
        Tenant tenant = require(id);
        if (tenant.getId().equals(caller.tenantId())) {
            throw ApiException.conflict("You cannot suspend your own organization");
        }
        tenant.suspend(reason, caller.email(), clock.instant());
        tenants.save(tenant);
        audit.record(id, Action.TENANT_SUSPENDED, caller.email(), TENANT, id, reason);
        return TenantResponse.from(tenant);
    }

    /**
     * Re-activates a suspended organization.
     *
     * @param id     The organization identifier.
     * @param caller The platform operator.
     * @return The updated organization.
     */
    public TenantResponse activate(String id, AuthenticatedPrincipal caller) {
        Tenant tenant = require(id);
        tenant.activate(caller.email(), clock.instant());
        tenants.save(tenant);
        audit.record(id, Action.TENANT_ACTIVATED, caller.email(), TENANT, id, null);
        return TenantResponse.from(tenant);
    }

    private Tenant require(String id) {
        return tenants.findById(id)
                .orElseThrow(() -> ApiException.notFound("Organization not found: " + id));
    }
}
