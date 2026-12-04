package com.ledger_core.ledger_core.v2.security;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTest {

    @Test
    void onlyPlatformAdminCanManageTenants() {
        for (Role role : Role.values()) {
            assertEquals(role == Role.PLATFORM_ADMIN, role.permissions().contains(Permission.TENANT_MANAGE), role.name());
        }
    }

    @Test
    void tenantAdminHoldsEveryTenantLevelPermission() {
        Set<Permission> expected = EnumSet.allOf(Permission.class);
        expected.remove(Permission.TENANT_MANAGE);
        assertEquals(expected, Role.TENANT_ADMIN.permissions());
    }

    @Test
    void readOnlyRolesHaveNoWritePermissions() {
        Set<Permission> writes = EnumSet.of(
                Permission.ACCOUNT_WRITE, Permission.JOURNAL_POST, Permission.JOURNAL_REVERSE,
                Permission.PERIOD_MANAGE, Permission.PERIOD_REOPEN, Permission.TEMPLATE_WRITE,
                Permission.TEMPLATE_POST, Permission.USER_MANAGE, Permission.TENANT_UPDATE);
        for (Role role : Arrays.asList(Role.VIEWER, Role.AUDITOR)) {
            assertTrue(Collections.disjoint(role.permissions(), writes), role.name());
        }
    }

    @Test
    void accountantCannotCloseOrReopenPeriods() {
        assertFalse(Role.ACCOUNTANT.permissions().contains(Permission.PERIOD_MANAGE));
        assertFalse(Role.ACCOUNTANT.permissions().contains(Permission.PERIOD_REOPEN));
        assertTrue(Role.CONTROLLER.permissions().contains(Permission.PERIOD_MANAGE));
    }

    @Test
    void effectivePermissionsAreTheUnionOfAllRoles() {
        Set<Permission> union = Role.permissionsOf(EnumSet.of(Role.VIEWER, Role.AUDITOR));
        assertTrue(union.contains(Permission.AUDIT_READ));
        assertTrue(union.contains(Permission.REPORT_READ));
        assertFalse(union.contains(Permission.JOURNAL_POST));
    }
}
