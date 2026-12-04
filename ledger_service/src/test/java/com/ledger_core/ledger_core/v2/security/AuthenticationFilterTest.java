package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.auth.application.AuthService;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthenticationFilterTest {

    private final AuthService authService = mock(AuthService.class);
    private final AuthenticationFilter filter = new AuthenticationFilter(authService);

    private static AuthenticatedPrincipal principal(String tenant, Role role) {
        return new AuthenticatedPrincipal("u1", tenant, "user@" + tenant + ".test", "User",
                EnumSet.of(role), false, "platform".equals(tenant));
    }

    private HttpServletRequest run(MockHttpServletRequest request) throws Exception {
        AtomicReference<HttpServletRequest> seen = new AtomicReference<>();
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                seen.set((HttpServletRequest) req);
            }
        });
        return seen.get();
    }

    private MockHttpServletRequest request(String tenantHeader, String userHeader) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v2/accounts");
        request.addHeader("Authorization", "Bearer token");
        if (tenantHeader != null) {
            request.addHeader("X-Tenant-ID", tenantHeader);
        }
        if (userHeader != null) {
            request.addHeader("X-User-ID", userHeader);
        }
        return request;
    }

    @Test
    void replacesSpoofedUserHeaderWithAuthenticatedEmail() throws Exception {
        when(authService.authenticate("token")).thenReturn(principal("acme", Role.ACCOUNTANT));
        HttpServletRequest seen = run(request("acme", "someone-else"));
        assertEquals("user@acme.test", seen.getHeader("X-User-ID"));
        assertEquals("acme", seen.getHeader("X-Tenant-ID"));
    }

    @Test
    void injectsTenantWhenHeaderIsMissing() throws Exception {
        when(authService.authenticate("token")).thenReturn(principal("acme", Role.VIEWER));
        assertEquals("acme", run(request(null, null)).getHeader("X-Tenant-ID"));
    }

    @Test
    void rejectsCrossTenantAccessForOrdinaryUsers() throws Exception {
        MockHttpServletRequest request = request("globex", null);
        when(authService.authenticate("token")).thenReturn(principal("acme", Role.TENANT_ADMIN));
        HttpServletRequest seen = run(request);
        assertNull(request.getAttribute(AuthenticationFilter.PRINCIPAL_ATTRIBUTE));
        assertEquals(403, assertInstanceOf(ApiException.class, request.getAttribute(AuthenticationFilter.ERROR_ATTRIBUTE)).status().value());
        assertNull(seen.getHeader("X-User-ID"));
    }

    @Test
    void platformOperatorsMayTargetAnotherTenant() throws Exception {
        when(authService.authenticate("token")).thenReturn(principal("platform", Role.PLATFORM_ADMIN));
        HttpServletRequest seen = run(request("Globex", null));
        assertEquals("globex", seen.getHeader("X-Tenant-ID"));
    }

    @Test
    void invalidTokenIsReportedAndIdentityHeadersAreStripped() throws Exception {
        MockHttpServletRequest request = request("acme", "spoofed");
        when(authService.authenticate("token")).thenThrow(ApiException.unauthorized("bad token"));
        HttpServletRequest seen = run(request);
        assertNotNull(request.getAttribute(AuthenticationFilter.ERROR_ATTRIBUTE));
        assertNull(seen.getHeader("X-User-ID"));
    }

    @Test
    void ignoresNonV2Paths() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/accounts");
        request.addHeader("X-User-ID", "kept");
        assertEquals("kept", run(request).getHeader("X-User-ID"));
    }
}
