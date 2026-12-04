package com.ledger_core.ledger_core.v2.tenants.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * An organization (tenant) that owns an isolated ledger. The identifier is the
 * tenant slug and is the value used as {@code tenantId} across all v2 records.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Document(collection = "tenants_v2")
public class Tenant {

    /** The reserved identifier of the platform organization. */
    public static final String PLATFORM_ID = "platform";

    private static final Pattern ID_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{1,38}[a-z0-9]$");

    @Id
    private String id;

    @Version
    private Long version;

    private String name;
    private String legalName;
    private String contactEmail;
    private TenantStatus status;
    private boolean system;
    private String statusReason;

    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    protected Tenant() {
    }

    /**
     * Creates an active organization.
     *
     * @param id           The unique slug (3-40 lowercase letters, digits or hyphens).
     * @param name         The display name.
     * @param legalName    The optional legal entity name.
     * @param contactEmail The optional contact email.
     * @param system       Whether this is the protected platform organization.
     * @param actor        The creator.
     * @param now          The creation time.
     * @return The new tenant.
     */
    public static Tenant create(
            String id, String name, String legalName, String contactEmail,
            boolean system, String actor, Instant now) {
        Tenant tenant = new Tenant();
        tenant.id = validateId(id);
        tenant.name = requireText(name, "name");
        tenant.legalName = blankToNull(legalName);
        tenant.contactEmail = blankToNull(contactEmail);
        tenant.status = TenantStatus.ACTIVE;
        tenant.system = system;
        tenant.createdAt = Objects.requireNonNull(now);
        tenant.createdBy = requireText(actor, "actor");
        tenant.updatedAt = now;
        tenant.updatedBy = actor;
        return tenant;
    }

    /**
     * Updates the organization profile.
     *
     * @param name         The new display name.
     * @param legalName    The new legal name.
     * @param contactEmail The new contact email.
     * @param actor        The user making the change.
     * @param now          The change time.
     */
    public void updateProfile(String name, String legalName, String contactEmail, String actor, Instant now) {
        this.name = requireText(name, "name");
        this.legalName = blankToNull(legalName);
        this.contactEmail = blankToNull(contactEmail);
        touch(actor, now);
    }

    /**
     * Suspends the organization.
     *
     * @param reason The reason for the suspension.
     * @param actor  The user making the change.
     * @param now    The change time.
     */
    public void suspend(String reason, String actor, Instant now) {
        if (system) {
            throw new IllegalArgumentException("The platform organization cannot be suspended");
        }
        this.status = TenantStatus.SUSPENDED;
        this.statusReason = requireText(reason, "reason");
        touch(actor, now);
    }

    /**
     * Re-activates a suspended organization.
     *
     * @param actor The user making the change.
     * @param now   The change time.
     */
    public void activate(String actor, Instant now) {
        this.status = TenantStatus.ACTIVE;
        this.statusReason = null;
        touch(actor, now);
    }

    /**
     * Returns whether users of this organization may sign in.
     *
     * @return True when active.
     */
    public boolean isActive() {
        return status == TenantStatus.ACTIVE;
    }

    private void touch(String actor, Instant now) {
        this.updatedAt = Objects.requireNonNull(now);
        this.updatedBy = requireText(actor, "actor");
    }

    private static String validateId(String id) {
        String value = requireText(id, "id").toLowerCase();
        if (!ID_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Organization ID must be 3-40 characters: lowercase letters, digits or hyphens, "
                            + "starting and ending with a letter or digit");
        }
        return value;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String getId() { return id; }
    public Long getVersion() { return version; }
    public String getName() { return name; }
    public String getLegalName() { return legalName; }
    public String getContactEmail() { return contactEmail; }
    public TenantStatus getStatus() { return status; }
    public boolean isSystem() { return system; }
    public String getStatusReason() { return statusReason; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
