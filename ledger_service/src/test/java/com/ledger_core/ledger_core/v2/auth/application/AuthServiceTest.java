package com.ledger_core.ledger_core.v2.auth.application;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.auth.api.AuthResponse;
import com.ledger_core.ledger_core.v2.auth.api.LoginRequest;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.JwtService;
import com.ledger_core.ledger_core.v2.security.PasswordService;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.security.SecurityProperties;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.infrastructure.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private final UserRepository users = mock(UserRepository.class);
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final PasswordService passwords = mock(PasswordService.class);
    private final SecurityAuditService audit = mock(SecurityAuditService.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final SecurityProperties properties =
            new SecurityProperties("auth-test-secret-auth-test-secret-123", Duration.ofHours(1), 2, Duration.ofMinutes(15), null);
    private final JwtService jwt = new JwtService(properties, clock);
    private final AuthService service = new AuthService(users, tenants, passwords, jwt, audit, properties, clock);

    private Tenant acme;
    private User user;

    @BeforeEach
    void setUp() {
        acme = Tenant.create("acme", "Acme", null, null, false, "system", NOW);
        user = User.create("acme", "ann@acme.test", "Ann", "hash", Set.of(Role.ACCOUNTANT), false, "system", NOW);
        when(tenants.findById("acme")).thenReturn(Optional.of(acme));
        when(users.findByTenantIdAndEmail("acme", "ann@acme.test")).thenReturn(Optional.of(user));
        when(users.findByIdAndTenantId(user.getId(), "acme")).thenReturn(Optional.of(user));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private LoginRequest login(String password) {
        return new LoginRequest(" ACME ", "Ann@Acme.test ", password);
    }

    @Test
    void successfulLoginIssuesATokenThatAuthenticates() {
        when(passwords.matches("right-pass-1", "hash")).thenReturn(true);

        AuthResponse response = service.login(login("right-pass-1"));
        AuthenticatedPrincipal principal = service.authenticate(response.accessToken());

        assertEquals("Bearer", response.tokenType());
        assertEquals(user.getId(), principal.userId());
        assertEquals(Set.of(Role.ACCOUNTANT), principal.roles());
        assertNotNull(user.getLastLoginAt());
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameError() {
        when(passwords.matches(any(), any())).thenReturn(false);
        when(users.findByTenantIdAndEmail("acme", "ghost@acme.test")).thenReturn(Optional.empty());

        ApiException wrongPassword = assertThrows(ApiException.class, () -> service.login(login("nope")));
        ApiException unknownUser = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("acme", "ghost@acme.test", "nope")));

        assertEquals(401, wrongPassword.status().value());
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
        verify(passwords).burnCheck("nope");
    }

    @Test
    void repeatedFailuresLockTheAccount() {
        when(passwords.matches(any(), any())).thenReturn(false);

        assertThrows(ApiException.class, () -> service.login(login("bad1")));
        assertThrows(ApiException.class, () -> service.login(login("bad2")));
        ApiException locked = assertThrows(ApiException.class, () -> service.login(login("bad3")));

        assertEquals(423, locked.status().value());
        assertEquals("ACCOUNT_LOCKED", locked.code());
    }

    @Test
    void lockedAccountRejectsTheCorrectPasswordUntilUnlocked() {
        when(passwords.matches(any(), any())).thenReturn(false);
        assertThrows(ApiException.class, () -> service.login(login("bad1")));
        assertThrows(ApiException.class, () -> service.login(login("bad2")));
        when(passwords.matches("right-pass-1", "hash")).thenReturn(true);

        assertEquals(423, assertThrows(ApiException.class, () -> service.login(login("right-pass-1"))).status().value());

        user.unlock("admin", NOW);
        assertNotNull(service.login(login("right-pass-1")).accessToken());
    }

    @Test
    void suspendedTenantBlocksLoginAfterPasswordCheck() {
        when(passwords.matches("right-pass-1", "hash")).thenReturn(true);
        acme.suspend("unpaid", "root", NOW);

        ApiException thrown = assertThrows(ApiException.class, () -> service.login(login("right-pass-1")));
        assertEquals("TENANT_SUSPENDED", thrown.code());
    }

    @Test
    void tokensStopWorkingAfterAPasswordChange() {
        when(passwords.matches("right-pass-1", "hash")).thenReturn(true);
        String token = service.login(login("right-pass-1")).accessToken();

        user.changePassword("new-hash", false, "ann", NOW);

        assertEquals(401, assertThrows(ApiException.class, () -> service.authenticate(token)).status().value());
    }

    @Test
    void tokensStopWorkingWhenTheUserIsDisabled() {
        when(passwords.matches("right-pass-1", "hash")).thenReturn(true);
        String token = service.login(login("right-pass-1")).accessToken();

        user.disable("admin", NOW);

        assertThrows(ApiException.class, () -> service.authenticate(token));
    }

    @Test
    void changingThePasswordRequiresTheCurrentOne() {
        when(passwords.matches("wrong", "hash")).thenReturn(false);
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal(
                user.getId(), "acme", user.getEmail(), "Ann", Set.of(Role.ACCOUNTANT), false, false);

        ApiException thrown = assertThrows(ApiException.class, () -> service.changePassword(principal, "wrong", "Brand-new-pass1"));
        assertEquals("INVALID_CURRENT_PASSWORD", thrown.code());
    }
}
