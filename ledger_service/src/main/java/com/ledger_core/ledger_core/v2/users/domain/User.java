package com.ledger_core.ledger_core.v2.users.domain;

import com.ledger_core.ledger_core.v2.security.Role;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * A person who signs in to an organization. Holds credentials, roles and
 * account-lock state. The email is the login name and is unique per tenant.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Document(collection = "users_v2")
@CompoundIndexes({
        @CompoundIndex(name = "idx_user_tenant_email", def = "{'tenantId': 1, 'email': 1}", unique = true),
        @CompoundIndex(name = "idx_user_tenant_status", def = "{'tenantId': 1, 'status': 1}")
})
public class User {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Id
    private String id;

    @Version
    private Long version;

    private String tenantId;
    private String email;
    private String displayName;
    private String passwordHash;
    private Set<Role> roles;
    private UserStatus status;
    private boolean mustChangePassword;
    private int tokenVersion;
    private int failedLoginAttempts;
    private Instant lockedUntil;
    private Instant lastLoginAt;
    private Instant passwordChangedAt;

    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;

    protected User() {
    }

    /**
     * Creates an active user.
     *
     * @param tenantId           The organization the user belongs to.
     * @param email              The login email.
     * @param displayName        The display name.
     * @param passwordHash       The BCrypt hash of the initial password.
     * @param roles              The initial roles (at least one).
     * @param mustChangePassword Whether the password is temporary.
     * @param actor              The creator.
     * @param now                The creation time.
     * @return The new user.
     */
    public static User create(
            String tenantId, String email, String displayName, String passwordHash,
            Set<Role> roles, boolean mustChangePassword, String actor, Instant now) {
        User user = new User();
        user.id = UUID.randomUUID().toString();
        user.tenantId = requireText(tenantId, "tenantId");
        user.email = normalizeEmail(email);
        user.displayName = requireText(displayName, "displayName");
        user.passwordHash = requireText(passwordHash, "passwordHash");
        user.roles = requireRoles(roles);
        user.status = UserStatus.ACTIVE;
        user.mustChangePassword = mustChangePassword;
        user.passwordChangedAt = Objects.requireNonNull(now);
        user.createdAt = now;
        user.createdBy = requireText(actor, "actor");
        user.updatedAt = now;
        user.updatedBy = actor;
        return user;
    }

    /**
     * Normalizes an email for storage and lookup.
     *
     * @param email The raw email.
     * @return The trimmed, lowercase email.
     */
    public static String normalizeEmail(String email) {
        String value = requireText(email, "email").toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("A valid email address is required");
        }
        return value;
    }

    public void updateProfile(String displayName, String actor, Instant now) {
        this.displayName = requireText(displayName, "displayName");
        touch(actor, now);
    }

    public void replaceRoles(Set<Role> newRoles, String actor, Instant now) {
        this.roles = requireRoles(newRoles);
        touch(actor, now);
    }

    /** Disables the account and invalidates all issued tokens. */
    public void disable(String actor, Instant now) {
        this.status = UserStatus.DISABLED;
        this.tokenVersion++;
        touch(actor, now);
    }

    public void enable(String actor, Instant now) {
        this.status = UserStatus.ACTIVE;
        clearLock();
        touch(actor, now);
    }

    /** Clears a lockout and the failed-attempt counter. */
    public void unlock(String actor, Instant now) {
        clearLock();
        touch(actor, now);
    }

    /**
     * Replaces the password and invalidates all issued tokens.
     *
     * @param newHash            The BCrypt hash of the new password.
     * @param mustChangePassword Whether the new password is temporary.
     * @param actor              The user making the change.
     * @param now                The change time.
     */
    public void changePassword(String newHash, boolean mustChangePassword, String actor, Instant now) {
        this.passwordHash = requireText(newHash, "passwordHash");
        this.mustChangePassword = mustChangePassword;
        this.passwordChangedAt = Objects.requireNonNull(now);
        this.tokenVersion++;
        clearLock();
        touch(actor, now);
    }

    public void recordSuccessfulLogin(Instant now) {
        this.lastLoginAt = now;
        clearLock();
    }

    /**
     * Records a failed login and locks the account when the limit is reached.
     *
     * @param maxAttempts  The number of consecutive failures that triggers a lock.
     * @param lockDuration How long to lock the account.
     * @param now          The attempt time.
     * @return True if this failure locked the account.
     */
    public boolean recordFailedLogin(int maxAttempts, Duration lockDuration, Instant now) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.lockedUntil = now.plus(lockDuration);
            this.failedLoginAttempts = 0;
            return true;
        }
        return false;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    private void clearLock() {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    private void touch(String actor, Instant now) {
        this.updatedAt = Objects.requireNonNull(now);
        this.updatedBy = requireText(actor, "actor");
    }

    private static Set<Role> requireRoles(Set<Role> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException("At least one role is required");
        }
        return copyOf(roles);
    }

    private static Set<Role> copyOf(Set<Role> roles) {
        EnumSet<Role> copy = EnumSet.noneOf(Role.class);
        copy.addAll(roles);
        return copy;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    public String getId() { return id; }
    public Long getVersion() { return version; }
    public String getTenantId() { return tenantId; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public String getPasswordHash() { return passwordHash; }
    public Set<Role> getRoles() { return roles == null ? EnumSet.noneOf(Role.class) : copyOf(roles); }
    public UserStatus getStatus() { return status; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public int getTokenVersion() { return tokenVersion; }
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public Instant getLockedUntil() { return lockedUntil; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public Instant getPasswordChangedAt() { return passwordChangedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
