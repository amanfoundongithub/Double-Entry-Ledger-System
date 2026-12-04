package com.ledger_core.ledger_core.v2.security;

/**
 * Fine-grained capabilities that can be granted through a {@link Role}.
 * Endpoints declare the permissions they require with {@link RequiresPermission}.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public enum Permission {

    ACCOUNT_READ("View the chart of accounts and account ledgers"),
    ACCOUNT_WRITE("Create, update, activate and deactivate accounts"),

    JOURNAL_READ("View journal entries"),
    JOURNAL_POST("Post journal entries"),
    JOURNAL_REVERSE("Reverse posted journal entries"),

    PERIOD_READ("View accounting periods"),
    PERIOD_MANAGE("Create periods, start adjustments and close periods"),
    PERIOD_REOPEN("Reopen or lock closed periods"),

    TEMPLATE_READ("View journal templates"),
    TEMPLATE_WRITE("Create, update and delete journal templates"),
    TEMPLATE_POST("Instantiate templates and advance schedules"),

    REPORT_READ("View financial statements and reports"),

    USER_READ("View users and roles of the organization"),
    USER_MANAGE("Create users, assign roles, disable accounts and reset passwords"),

    AUDIT_READ("View the security audit trail"),

    TENANT_UPDATE("Update the organization profile"),
    TENANT_MANAGE("Create, suspend and activate organizations (platform level)");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    /**
     * Returns a human-readable description of the capability.
     *
     * @return The permission description.
     */
    public String description() {
        return description;
    }
}
