package com.ledger_core.ledger_core.v2.users.api;

import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.domain.UserStatus;

import java.time.Instant;
import java.util.Set;

/**
 * API representation of a user. Never exposes credentials.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record UserResponse(
        String id,
        String tenantId,
        String email,
        String displayName,
        Set<Role> roles,
        UserStatus status,
        boolean mustChangePassword,
        boolean locked,
        Instant lockedUntil,
        Instant lastLoginAt,
        Instant createdAt,
        String createdBy,
        Instant updatedAt
) {

    /**
     * Maps a user to its API representation.
     *
     * @param user The user.
     * @param now  The current time, used to evaluate the lock.
     * @return The response.
     */
    public static UserResponse from(User user, Instant now) {
        return new UserResponse(
                user.getId(), user.getTenantId(), user.getEmail(), user.getDisplayName(),
                user.getRoles(), user.getStatus(), user.isMustChangePassword(),
                user.isLocked(now), user.getLockedUntil(), user.getLastLoginAt(),
                user.getCreatedAt(), user.getCreatedBy(), user.getUpdatedAt());
    }
}
