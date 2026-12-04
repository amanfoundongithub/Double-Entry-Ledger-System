package com.ledger_core.ledger_core.v2.auth.api;

import com.ledger_core.ledger_core.v2.auth.application.AuthService;
import com.ledger_core.ledger_core.v2.security.AccessLevel;
import com.ledger_core.ledger_core.v2.security.AccessLevel.Level;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sign-in, token refresh, current-session and password endpoints.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/auth")
public class AuthController {

    private final AuthService authService;

    /**
     * Signs in with organization, email and password.
     *
     * @param request The credentials.
     * @return A bearer token and the session.
     */
    @AccessLevel(Level.PUBLIC)
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Issues a new token for the current session.
     *
     * @param principal The authenticated caller.
     * @return A new bearer token and the session.
     */
    @AccessLevel(Level.AUTHENTICATED)
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(authService.refresh(principal));
    }

    /**
     * Describes the current user, organization and permissions.
     *
     * @param principal The authenticated caller.
     * @return The session.
     */
    @AccessLevel(Level.SELF_SERVICE)
    @GetMapping("/me")
    public ResponseEntity<SessionResponse> me(AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(authService.session(principal));
    }

    /**
     * Changes the caller's password and issues a replacement token.
     *
     * @param principal The authenticated caller.
     * @param request   The current and new passwords.
     * @return A new bearer token and the session.
     */
    @AccessLevel(Level.SELF_SERVICE)
    @PostMapping("/change-password")
    public ResponseEntity<AuthResponse> changePassword(
            AuthenticatedPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        return ResponseEntity.ok(authService.changePassword(principal, request.currentPassword(), request.newPassword()));
    }
}
