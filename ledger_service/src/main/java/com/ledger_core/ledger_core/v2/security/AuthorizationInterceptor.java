package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.audit.domain.SecurityAuditEvent.Action;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.List;

/**
 * Enforces the access policy declared on v2 endpoints. Endpoints without
 * {@link RequiresPermission} or {@link AccessLevel} are denied, so a new
 * endpoint is never accidentally exposed.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Component
public class AuthorizationInterceptor implements HandlerInterceptor {

    private final SecurityAuditService audit;

    public AuthorizationInterceptor(SecurityAuditService audit) {
        this.audit = audit;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method) || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        RequiresPermission requirement = find(method, RequiresPermission.class);
        AccessLevel level = find(method, AccessLevel.class);
        if (requirement == null && level != null && level.value() == AccessLevel.Level.PUBLIC) {
            return true;
        }

        if (request.getAttribute(AuthenticationFilter.ERROR_ATTRIBUTE) instanceof ApiException error) {
            throw error;
        }
        if (!(request.getAttribute(AuthenticationFilter.PRINCIPAL_ATTRIBUTE) instanceof AuthenticatedPrincipal principal)) {
            throw ApiException.unauthorized("Authentication required");
        }
        if (requirement == null && level == null) {
            throw ApiException.forbidden("No access policy is defined for this endpoint");
        }

        boolean selfService = requirement == null && level.value() == AccessLevel.Level.SELF_SERVICE;
        if (principal.mustChangePassword() && !selfService) {
            throw new ApiException(HttpStatus.FORBIDDEN, "PASSWORD_CHANGE_REQUIRED",
                    "You must change your temporary password before continuing");
        }

        if (requirement != null) {
            List<Permission> missing = Arrays.stream(requirement.value())
                    .filter(permission -> !principal.has(permission))
                    .toList();
            if (!missing.isEmpty()) {
                audit.record(principal.tenantId(), Action.ACCESS_DENIED, principal.email(), "ENDPOINT",
                        request.getMethod() + " " + request.getRequestURI(), "missing=" + missing);
                throw ApiException.forbidden("Missing permission: " + missing.stream().map(Enum::name).toList());
            }
        }
        return true;
    }

    /** Looks for the annotation on the method first and then on the controller class. */
    private static <A extends java.lang.annotation.Annotation> A find(HandlerMethod method, Class<A> type) {
        A annotation = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), type);
        return annotation != null ? annotation : AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), type);
    }
}
