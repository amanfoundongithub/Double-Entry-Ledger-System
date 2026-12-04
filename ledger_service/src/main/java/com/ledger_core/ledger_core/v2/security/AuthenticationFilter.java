package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.auth.application.AuthService;
import com.ledger_core.ledger_core.v2.shared.constants.HeaderConstants;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Authenticates v2 requests from the bearer token and makes the identity
 * trustworthy for controllers: {@code X-User-ID} is always replaced by the
 * authenticated user's email, and {@code X-Tenant-ID} must match the user's
 * organization unless the caller is a platform operator.
 *
 * <p>Failures are stored on the request and raised by
 * {@link AuthorizationInterceptor} so that they pass through the regular v2
 * exception handling.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    /** Request attribute holding the {@link AuthenticatedPrincipal}. */
    public static final String PRINCIPAL_ATTRIBUTE = AuthenticationFilter.class.getName() + ".principal";

    /** Request attribute holding the {@link ApiException} raised while authenticating. */
    public static final String ERROR_ATTRIBUTE = AuthenticationFilter.class.getName() + ".error";

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    public AuthenticationFilter(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v2/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain
    ) throws ServletException, IOException {
        String tenantOverride = null;
        String actor = null;

        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            try {
                AuthenticatedPrincipal principal = authService.authenticate(authorization.substring(BEARER_PREFIX.length()).trim());
                tenantOverride = resolveTenant(principal, request.getHeader(HeaderConstants.X_TENANT_ID_KEY));
                actor = principal.email();
                request.setAttribute(PRINCIPAL_ATTRIBUTE, principal);
            } catch (ApiException e) {
                request.setAttribute(ERROR_ATTRIBUTE, e);
            }
        }
        chain.doFilter(new IdentityHeaderRequest(request, tenantOverride, actor), response);
    }

    private String resolveTenant(AuthenticatedPrincipal principal, String requested) {
        if (requested == null || requested.isBlank()) {
            return principal.tenantId();
        }
        String normalized = requested.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals(principal.tenantId()) && !principal.isPlatformOperator()) {
            throw ApiException.forbidden("Access to another organization is not allowed");
        }
        return normalized;
    }

    /** Overrides the identity headers so downstream code only sees verified values. */
    private static final class IdentityHeaderRequest extends HttpServletRequestWrapper {

        private final String tenantId;
        private final String actor;

        IdentityHeaderRequest(HttpServletRequest request, String tenantId, String actor) {
            super(request);
            this.tenantId = tenantId;
            this.actor = actor;
        }

        @Override
        public String getHeader(String name) {
            if (HeaderConstants.X_USER_ID_KEY.equalsIgnoreCase(name)) {
                return actor;
            }
            if (HeaderConstants.X_TENANT_ID_KEY.equalsIgnoreCase(name) && tenantId != null) {
                return tenantId;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (HeaderConstants.X_USER_ID_KEY.equalsIgnoreCase(name)) {
                return actor == null ? Collections.emptyEnumeration() : Collections.enumeration(List.of(actor));
            }
            if (HeaderConstants.X_TENANT_ID_KEY.equalsIgnoreCase(name) && tenantId != null) {
                return Collections.enumeration(List.of(tenantId));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
            names.removeIf(HeaderConstants.X_USER_ID_KEY::equalsIgnoreCase);
            if (actor != null) {
                names.add(HeaderConstants.X_USER_ID_KEY);
            }
            if (tenantId != null) {
                names.removeIf(HeaderConstants.X_TENANT_ID_KEY::equalsIgnoreCase);
                names.add(HeaderConstants.X_TENANT_ID_KEY);
            }
            return Collections.enumeration(names);
        }
    }
}
