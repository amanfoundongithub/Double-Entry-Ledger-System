package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

class AuthorizationInterceptorTest {

    static class Sample {
        @RequiresPermission(Permission.JOURNAL_POST)
        public void post() {
        }

        @RequiresPermission({Permission.TEMPLATE_POST, Permission.JOURNAL_POST})
        public void both() {
        }

        @AccessLevel(AccessLevel.Level.PUBLIC)
        public void open() {
        }

        @AccessLevel(AccessLevel.Level.SELF_SERVICE)
        public void self() {
        }

        public void unannotated() {
        }
    }

    private final SecurityAuditService audit = mock(SecurityAuditService.class);
    private final AuthorizationInterceptor interceptor = new AuthorizationInterceptor(audit);
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v2/x");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @BeforeEach
    void clear() {
        request.removeAttribute(AuthenticationFilter.PRINCIPAL_ATTRIBUTE);
    }

    private HandlerMethod handler(String name) throws NoSuchMethodException {
        return new HandlerMethod(new Sample(), Sample.class.getMethod(name));
    }

    private void signIn(boolean mustChange, Role... roles) {
        Set<Role> set = EnumSet.noneOf(Role.class);
        set.addAll(java.util.List.of(roles));
        request.setAttribute(AuthenticationFilter.PRINCIPAL_ATTRIBUTE,
                new AuthenticatedPrincipal("u1", "acme", "u@acme.test", "U", set, mustChange, false));
    }

    private int statusOf(String handlerName) throws NoSuchMethodException {
        return assertThrows(ApiException.class,
                () -> interceptor.preHandle(request, response, handler(handlerName))).status().value();
    }

    @Test
    void publicEndpointNeedsNoToken() throws Exception {
        assertTrue(interceptor.preHandle(request, response, handler("open")));
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        assertEquals(401, statusOf("post"));
    }

    @Test
    void errorRaisedWhileAuthenticatingIsSurfaced() throws Exception {
        request.setAttribute(AuthenticationFilter.ERROR_ATTRIBUTE,
                new ApiException(HttpStatus.FORBIDDEN, "TENANT_SUSPENDED", "suspended"));
        ApiException thrown = assertThrows(ApiException.class, () -> interceptor.preHandle(request, response, handler("post")));
        assertEquals("TENANT_SUSPENDED", thrown.code());
    }

    @Test
    void allowsCallerHoldingThePermission() throws Exception {
        signIn(false, Role.ACCOUNTANT);
        assertTrue(interceptor.preHandle(request, response, handler("post")));
    }

    @Test
    void deniesAndAuditsCallerMissingThePermission() throws Exception {
        signIn(false, Role.VIEWER);
        assertEquals(403, statusOf("post"));
        verify(audit).record(eq("acme"), any(), eq("u@acme.test"), eq("ENDPOINT"), any(), any());
    }

    @Test
    void requiresAllListedPermissions() throws Exception {
        signIn(false, Role.AUDITOR);
        assertEquals(403, statusOf("both"));
        signIn(false, Role.ACCOUNTANT);
        assertTrue(interceptor.preHandle(request, response, handler("both")));
    }

    @Test
    void deniesEndpointsWithoutAPolicy() throws Exception {
        signIn(false, Role.TENANT_ADMIN);
        assertEquals(403, statusOf("unannotated"));
    }

    @Test
    void temporaryPasswordOnlyAllowsSelfServiceEndpoints() throws Exception {
        signIn(true, Role.TENANT_ADMIN);
        ApiException thrown = assertThrows(ApiException.class, () -> interceptor.preHandle(request, response, handler("post")));
        assertEquals("PASSWORD_CHANGE_REQUIRED", thrown.code());
        assertTrue(interceptor.preHandle(request, response, handler("self")));
    }
}
