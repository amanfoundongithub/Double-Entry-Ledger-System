package com.ledger_core.ledger_core.v2.users.api;

/**
 * A user together with a one-time temporary password, present only when the
 * server generated one.
 *
 * @param user              The user.
 * @param temporaryPassword The generated password, shown once, or null.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record UserCredentialResponse(UserResponse user, String temporaryPassword) {
}
