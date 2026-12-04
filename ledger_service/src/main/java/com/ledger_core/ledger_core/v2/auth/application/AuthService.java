package com.ledger_core.ledger_core.v2.auth.application;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.auth.api.AuthResponse;
import com.ledger_core.ledger_core.v2.auth.api.LoginRequest;
import com.ledger_core.ledger_core.v2.auth.api.SessionResponse;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.JwtService;
import com.ledger_core.ledger_core.v2.security.JwtService.IssuedToken;
import com.ledger_core.ledger_core.v2.security.JwtService.TokenClaims;
import com.ledger_core.ledger_core.v2.security.PasswordService;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.security.SecurityProperties;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.tenants.api.TenantResponse;
import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.api.UserResponse;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.infrastructure.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

/**
 * Handles sign-in, token refresh, password changes and resolving the caller
 * of a request from an access token.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid organization, email or password";

    private final UserRepository users;
    private final TenantRepository tenants;
    private final PasswordService passwords;
    private final JwtService jwt;
    private final SecurityAuditService audit;
    private final SecurityProperties properties;
    private final Clock clock;

    public AuthService(
            UserRepository users, TenantRepository tenants, PasswordService passwords, JwtService jwt,
            SecurityAuditService audit, SecurityProperties properties, Clock clock) {
        this.users = users;
        this.tenants = tenants;
        this.passwords = passwords;
        this.jwt = jwt;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Signs a user in.
     *
     * @param request The credentials.
     * @return The access token and session.
     */
    public AuthResponse login(LoginRequest request) {
        String tenantId = request.tenantId().trim().toLowerCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();

        Tenant tenant = tenants.findById(tenantId).orElse(null);
        User user = tenant == null ? null : users.findByTenantIdAndEmail(tenantId, email).orElse(null);
        if (user == null) {
            passwords.burnCheck(request.password());
            if (tenant != null) {
                audit.record(tenantId, Action.LOGIN_FAILED, email, "USER", null, "unknown user");
            }
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        if (user.isLocked(now)) {
            audit.record(tenantId, Action.LOGIN_FAILED, email, "USER", user.getId(), "account locked");
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                    "Too many failed attempts. Try again later or ask an administrator to unlock the account.");
        }
        if (!passwords.matches(request.password(), user.getPasswordHash())) {
            boolean locked = user.recordFailedLogin(properties.maxFailedLogins(), properties.lockDuration(), now);
            users.save(user);
            audit.record(tenantId, locked ? Action.ACCOUNT_LOCKED : Action.LOGIN_FAILED, email, "USER", user.getId(),
                    locked ? "locked after repeated failures" : "bad password");
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        if (!user.isActive()) {
            audit.record(tenantId, Action.LOGIN_FAILED, email, "USER", user.getId(), "account disabled");
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account has been disabled");
        }
        if (!tenant.isActive()) {
            audit.record(tenantId, Action.LOGIN_FAILED, email, "USER", user.getId(), "organization suspended");
            throw new ApiException(HttpStatus.FORBIDDEN, "TENANT_SUSPENDED", "This organization has been suspended");
        }

        user.recordSuccessfulLogin(now);
        users.save(user);
        audit.record(tenantId, Action.LOGIN_SUCCEEDED, email, "USER", user.getId(), null);
        return issue(user, tenant);
    }

    /**
     * Issues a new token for the current caller.
     *
     * @param principal The authenticated caller.
     * @return The new token and session.
     */
    public AuthResponse refresh(AuthenticatedPrincipal principal) {
        return issue(requireUser(principal), requireTenant(principal.tenantId()));
    }

    /**
     * Describes the current caller.
     *
     * @param principal The authenticated caller.
     * @return The caller's session.
     */
    public SessionResponse session(AuthenticatedPrincipal principal) {
        return sessionOf(requireUser(principal), requireTenant(principal.tenantId()));
    }

    /**
     * Replaces the caller's password and returns a new token, since the change
     * invalidates all earlier tokens.
     *
     * @param principal       The authenticated caller.
     * @param currentPassword The current password.
     * @param newPassword     The new password.
     * @return The new token and session.
     */
    public AuthResponse changePassword(AuthenticatedPrincipal principal, String currentPassword, String newPassword) {
        User user = requireUser(principal);
        if (!passwords.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }
        if (currentPassword.equals(newPassword)) {
            throw new IllegalArgumentException("New password must differ from the current password");
        }
        user.changePassword(passwords.hash(newPassword), false, user.getEmail(), clock.instant());
        users.save(user);
        audit.record(user.getTenantId(), Action.PASSWORD_CHANGED, user.getEmail(), "USER", user.getId(), null);
        return issue(user, requireTenant(user.getTenantId()));
    }

    /**
     * Resolves the caller of a request from a bearer token, checking the
     * current state of the user and organization.
     *
     * @param token The serialized access token.
     * @return The authenticated caller.
     * @throws ApiException With status 401 or 403 when the token or account is not usable.
     */
    public AuthenticatedPrincipal authenticate(String token) {
        TokenClaims claims = jwt.verify(token);
        User user = users.findByIdAndTenantId(claims.userId(), claims.tenantId())
                .orElseThrow(() -> ApiException.unauthorized("Account no longer exists"));
        if (user.getTokenVersion() != claims.tokenVersion()) {
            throw ApiException.unauthorized("Session is no longer valid; sign in again");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "This account has been disabled");
        }
        Tenant tenant = requireTenant(user.getTenantId());
        if (!tenant.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TENANT_SUSPENDED", "This organization has been suspended");
        }
        return new AuthenticatedPrincipal(
                user.getId(), user.getTenantId(), user.getEmail(), user.getDisplayName(),
                user.getRoles(), user.isMustChangePassword(), tenant.isSystem());
    }

    private AuthResponse issue(User user, Tenant tenant) {
        IssuedToken token = jwt.issue(user.getId(), user.getTenantId(), user.getTokenVersion());
        return new AuthResponse(token.value(), "Bearer", token.expiresAt(), sessionOf(user, tenant));
    }

    private SessionResponse sessionOf(User user, Tenant tenant) {
        return new SessionResponse(
                UserResponse.from(user, clock.instant()), TenantResponse.from(tenant),
                user.getRoles(), Role.permissionsOf(user.getRoles()));
    }

    private User requireUser(AuthenticatedPrincipal principal) {
        return users.findByIdAndTenantId(principal.userId(), principal.tenantId())
                .orElseThrow(() -> ApiException.unauthorized("Account no longer exists"));
    }

    private Tenant requireTenant(String tenantId) {
        return tenants.findById(tenantId)
                .orElseThrow(() -> ApiException.unauthorized("Organization no longer exists"));
    }
}
