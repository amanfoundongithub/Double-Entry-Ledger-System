package com.ledger_core.ledger_core.v2.auth.api;

import java.time.Instant;

/**
 * A freshly issued access token and the session it represents.
 *
 * @param accessToken The bearer token.
 * @param tokenType   Always {@code Bearer}.
 * @param expiresAt   When the token expires.
 * @param session     The caller's session details.
 * @author amanfoundongithub
 * @version 2.2.0
 */
public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, SessionResponse session) {
}
