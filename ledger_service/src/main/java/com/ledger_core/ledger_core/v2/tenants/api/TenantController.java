package com.ledger_core.ledger_core.v2.tenants.api;

import com.ledger_core.ledger_core.v2.security.AccessLevel;
import com.ledger_core.ledger_core.v2.security.AccessLevel.Level;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;
import com.ledger_core.ledger_core.v2.tenants.application.TenantService;
import com.ledger_core.ledger_core.v2.tenants.domain.TenantStatus;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * Organization (tenant) management. Platform operators manage every
 * organization; organization administrators can read and update their own
 * through the {@code /current} endpoints.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/tenants")
public class TenantController {

    private final TenantService tenantService;

    /**
     * Creates an organization with its first administrator.
     *
     * @param principal The platform operator.
     * @param request   The creation request.
     * @return The organization, its administrator and any generated password.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @PostMapping
    public ResponseEntity<TenantCreatedResponse> createTenant(
            AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateTenantRequest request
    ) {
        TenantCreatedResponse response = tenantService.create(request, principal);
        return ResponseEntity.created(URI.create("/api/v2/tenants/" + response.tenant().id())).body(response);
    }

    /**
     * Lists organizations.
     *
     * @param status   An optional status filter.
     * @param q        An optional text filter on name and identifier.
     * @param pageable The page and sort configuration.
     * @return A page of organizations.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @GetMapping
    public ResponseEntity<Page<TenantResponse>> listTenants(
            @RequestParam(required = false) TenantStatus status,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(tenantService.list(status, q, pageable));
    }

    /**
     * Retrieves the caller's organization.
     *
     * @param tenantId The effective organization.
     * @return The organization.
     */
    @AccessLevel(Level.AUTHENTICATED)
    @GetMapping("/current")
    public ResponseEntity<TenantResponse> getCurrent(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId
    ) {
        return ResponseEntity.ok(tenantService.get(tenantId));
    }

    /**
     * Updates the caller's organization profile.
     *
     * @param tenantId  The effective organization.
     * @param principal The organization administrator.
     * @param request   The new profile.
     * @return The updated organization.
     */
    @RequiresPermission(Permission.TENANT_UPDATE)
    @PutMapping("/current")
    public ResponseEntity<TenantResponse> updateCurrent(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @Valid @RequestBody UpdateTenantRequest request
    ) {
        return ResponseEntity.ok(tenantService.update(tenantId, request, principal));
    }

    /**
     * Retrieves an organization.
     *
     * @param id The organization identifier.
     * @return The organization.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @GetMapping("/{id}")
    public ResponseEntity<TenantResponse> getTenant(@PathVariable String id) {
        return ResponseEntity.ok(tenantService.get(id));
    }

    /**
     * Updates an organization profile.
     *
     * @param id        The organization identifier.
     * @param principal The platform operator.
     * @param request   The new profile.
     * @return The updated organization.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @PutMapping("/{id}")
    public ResponseEntity<TenantResponse> updateTenant(
            @PathVariable String id,
            AuthenticatedPrincipal principal,
            @Valid @RequestBody UpdateTenantRequest request
    ) {
        return ResponseEntity.ok(tenantService.update(id, request, principal));
    }

    /**
     * Suspends an organization.
     *
     * @param id        The organization identifier.
     * @param principal The platform operator.
     * @param request   The suspension reason.
     * @return The updated organization.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @PatchMapping("/{id}/suspend")
    public ResponseEntity<TenantResponse> suspendTenant(
            @PathVariable String id,
            AuthenticatedPrincipal principal,
            @Valid @RequestBody SuspendTenantRequest request
    ) {
        return ResponseEntity.ok(tenantService.suspend(id, request.reason(), principal));
    }

    /**
     * Re-activates an organization.
     *
     * @param id        The organization identifier.
     * @param principal The platform operator.
     * @return The updated organization.
     */
    @RequiresPermission(Permission.TENANT_MANAGE)
    @PatchMapping("/{id}/activate")
    public ResponseEntity<TenantResponse> activateTenant(
            @PathVariable String id,
            AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(tenantService.activate(id, principal));
    }
}
