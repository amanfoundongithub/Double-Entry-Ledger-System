package com.ledger_core.ledger_core.v2.users.api;

import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.Permission;
import com.ledger_core.ledger_core.v2.security.RequiresPermission;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;
import com.ledger_core.ledger_core.v2.users.application.UserService;
import com.ledger_core.ledger_core.v2.users.domain.UserStatus;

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
import java.util.List;

/**
 * User and role management inside the organization given by
 * {@code X-Tenant-ID}. Platform operators may target any organization.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2")
public class UserController {

    private final UserService userService;

    /**
     * Lists the built-in roles with their permissions.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @return The role catalog, flagged with what the caller may assign.
     */
    @RequiresPermission(Permission.USER_READ)
    @GetMapping("/roles")
    public ResponseEntity<List<RoleResponse>> listRoles(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(userService.roleCatalog(tenantId, principal));
    }

    /**
     * Creates a user.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param request   The creation request.
     * @return The user and any generated temporary password.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PostMapping("/users")
    public ResponseEntity<UserCredentialResponse> createUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateUserRequest request
    ) {
        UserCredentialResponse response = userService.create(tenantId, principal, request);
        return ResponseEntity.created(URI.create("/api/v2/users/" + response.user().id())).body(response);
    }

    /**
     * Lists users.
     *
     * @param tenantId The effective organization.
     * @param q        An optional text filter on email and name.
     * @param status   An optional status filter.
     * @param role     An optional role filter.
     * @param pageable The page and sort configuration.
     * @return A page of users.
     */
    @RequiresPermission(Permission.USER_READ)
    @GetMapping("/users")
    public ResponseEntity<Page<UserResponse>> listUsers(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) Role role,
            @PageableDefault(size = 20, sort = "displayName", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return ResponseEntity.ok(userService.list(tenantId, q, status, role, pageable));
    }

    /**
     * Retrieves a user.
     *
     * @param tenantId The effective organization.
     * @param id       The user identifier.
     * @return The user.
     */
    @RequiresPermission(Permission.USER_READ)
    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(userService.get(tenantId, id));
    }

    /**
     * Updates a user's profile.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @param request   The new profile.
     * @return The updated user.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PutMapping("/users/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return ResponseEntity.ok(userService.updateProfile(tenantId, id, request.displayName(), principal));
    }

    /**
     * Replaces the roles of a user.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @param request   The new roles.
     * @return The updated user.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PutMapping("/users/{id}/roles")
    public ResponseEntity<UserResponse> updateRoles(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody UpdateRolesRequest request
    ) {
        return ResponseEntity.ok(userService.replaceRoles(tenantId, id, request.roles(), principal));
    }

    /**
     * Disables a user.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @return The updated user.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PatchMapping("/users/{id}/disable")
    public ResponseEntity<UserResponse> disableUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(userService.disable(tenantId, id, principal));
    }

    /**
     * Enables a user.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @return The updated user.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PatchMapping("/users/{id}/enable")
    public ResponseEntity<UserResponse> enableUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(userService.enable(tenantId, id, principal));
    }

    /**
     * Clears a login lockout.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @return The updated user.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PatchMapping("/users/{id}/unlock")
    public ResponseEntity<UserResponse> unlockUser(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(userService.unlock(tenantId, id, principal));
    }

    /**
     * Resets a user's password to a generated temporary one.
     *
     * @param tenantId  The effective organization.
     * @param principal The caller.
     * @param id        The user identifier.
     * @return The user and the temporary password, shown once.
     */
    @RequiresPermission(Permission.USER_MANAGE)
    @PostMapping("/users/{id}/reset-password")
    public ResponseEntity<UserCredentialResponse> resetPassword(
            @RequestHeader(HeaderConstants.X_TENANT_ID_KEY) String tenantId,
            AuthenticatedPrincipal principal,
            @PathVariable String id
    ) {
        return ResponseEntity.ok(userService.resetPassword(tenantId, id, principal));
    }
}
