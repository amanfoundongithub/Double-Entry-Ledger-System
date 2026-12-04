package com.ledger_core.ledger_core.v2.security;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import static com.ledger_core.ledger_core.v2.security.Permission.*;

/**
 * Built-in roles and the permissions they grant. A user may hold several roles;
 * the effective permissions are the union of all of them.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public enum Role {

    /** Operates the platform: manages organizations and their administrators. */
    PLATFORM_ADMIN(
            "Platform administrator",
            "Creates and suspends organizations and manages their administrators.",
            true,
            EnumSet.of(TENANT_MANAGE, USER_READ, USER_MANAGE, AUDIT_READ)),

    /** Owns an organization: full control of the ledger and its users. */
    TENANT_ADMIN(
            "Organization admin",
            "Full control of the organization's ledger, users and settings.",
            false,
            EnumSet.of(
                    ACCOUNT_READ, ACCOUNT_WRITE,
                    JOURNAL_READ, JOURNAL_POST, JOURNAL_REVERSE,
                    PERIOD_READ, PERIOD_MANAGE, PERIOD_REOPEN,
                    TEMPLATE_READ, TEMPLATE_WRITE, TEMPLATE_POST,
                    REPORT_READ, USER_READ, USER_MANAGE, AUDIT_READ, TENANT_UPDATE)),

    /** Oversees the books: period close, reversals and account maintenance. */
    CONTROLLER(
            "Controller",
            "Manages accounts, periods and templates, and posts or reverses entries.",
            false,
            EnumSet.of(
                    ACCOUNT_READ, ACCOUNT_WRITE,
                    JOURNAL_READ, JOURNAL_POST, JOURNAL_REVERSE,
                    PERIOD_READ, PERIOD_MANAGE, PERIOD_REOPEN,
                    TEMPLATE_READ, TEMPLATE_WRITE, TEMPLATE_POST,
                    REPORT_READ, AUDIT_READ)),

    /** Day-to-day bookkeeping. */
    ACCOUNTANT(
            "Accountant",
            "Posts journal entries and uses templates; cannot close or reopen periods.",
            false,
            EnumSet.of(
                    ACCOUNT_READ, ACCOUNT_WRITE,
                    JOURNAL_READ, JOURNAL_POST,
                    PERIOD_READ,
                    TEMPLATE_READ, TEMPLATE_POST,
                    REPORT_READ)),

    /** Read-only access, including the audit trail. */
    AUDITOR(
            "Auditor",
            "Read-only access to the ledger, reports, users and audit trail.",
            false,
            EnumSet.of(
                    ACCOUNT_READ, JOURNAL_READ, PERIOD_READ, TEMPLATE_READ,
                    REPORT_READ, USER_READ, AUDIT_READ)),

    /** Read-only access to ledger data and reports. */
    VIEWER(
            "Viewer",
            "Read-only access to accounts, journals, periods and reports.",
            false,
            EnumSet.of(ACCOUNT_READ, JOURNAL_READ, PERIOD_READ, TEMPLATE_READ, REPORT_READ));

    private final String label;
    private final String description;
    private final boolean platformRole;
    private final Set<Permission> permissions;

    Role(String label, String description, boolean platformRole, Set<Permission> permissions) {
        this.label = label;
        this.description = description;
        this.platformRole = platformRole;
        this.permissions = Collections.unmodifiableSet(permissions);
    }

    /**
     * Returns the display name of the role.
     *
     * @return The role label.
     */
    public String label() {
        return label;
    }

    /**
     * Returns a summary of what the role is for.
     *
     * @return The role description.
     */
    public String description() {
        return description;
    }

    /**
     * Returns whether the role can only be held inside the platform organization.
     *
     * @return True for platform-level roles.
     */
    public boolean isPlatformRole() {
        return platformRole;
    }

    /**
     * Returns the permissions granted by this role.
     *
     * @return An unmodifiable permission set.
     */
    public Set<Permission> permissions() {
        return permissions;
    }

    /**
     * Returns the role that must always have at least one active holder in an
     * organization.
     *
     * @param systemTenant Whether the organization is the platform organization.
     * @return The administrative role of the organization.
     */
    public static Role administratorOf(boolean systemTenant) {
        return systemTenant ? PLATFORM_ADMIN : TENANT_ADMIN;
    }

    /**
     * Computes the union of the permissions of the supplied roles.
     *
     * @param roles The roles held by a user.
     * @return The effective permissions.
     */
    public static Set<Permission> permissionsOf(Set<Role> roles) {
        EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
        if (roles != null) {
            roles.forEach(role -> result.addAll(role.permissions));
        }
        return result;
    }
}
