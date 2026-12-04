package com.ledger_core.ledger_core.v2.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards against shipping a v2 endpoint that would be denied (or worse, forgotten) at runtime. */
class AccessPolicyCoverageTest {

    @Test
    void everyV2EndpointDeclaresAnAccessPolicy() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        List<String> unprotected = new ArrayList<>();
        int endpoints = 0;
        for (BeanDefinition definition : scanner.findCandidateComponents("com.ledger_core.ledger_core.v2")) {
            Class<?> controller = Class.forName(definition.getBeanClassName());
            boolean classPolicy = hasPolicy(controller);
            for (Method method : controller.getDeclaredMethods()) {
                if (AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class) == null) {
                    continue;
                }
                endpoints++;
                if (!classPolicy && !hasPolicy(method)) {
                    unprotected.add(controller.getSimpleName() + "#" + method.getName());
                }
            }
        }
        assertTrue(endpoints > 40, "expected to discover the v2 endpoints but found " + endpoints);
        assertTrue(unprotected.isEmpty(), "Endpoints without @RequiresPermission or @AccessLevel: " + unprotected);
        assertFalse(unprotected.contains("AuthController#login"));
    }

    private static boolean hasPolicy(java.lang.reflect.AnnotatedElement element) {
        return AnnotatedElementUtils.findMergedAnnotation(element, RequiresPermission.class) != null
                || AnnotatedElementUtils.findMergedAnnotation(element, AccessLevel.class) != null;
    }
}
