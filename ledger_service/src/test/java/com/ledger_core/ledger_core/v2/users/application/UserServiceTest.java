package com.ledger_core.ledger_core.v2.users.application;

import com.ledger_core.ledger_core.v2.audit.application.SecurityAuditService;
import com.ledger_core.ledger_core.v2.security.AuthenticatedPrincipal;
import com.ledger_core.ledger_core.v2.security.PasswordService;
import com.ledger_core.ledger_core.v2.security.Role;
import com.ledger_core.ledger_core.v2.shared.exceptions.ApiException;
import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.api.CreateUserRequest;
import com.ledger_core.ledger_core.v2.users.api.UserCredentialResponse;
import com.ledger_core.ledger_core.v2.users.api.UserResponse;
import com.ledger_core.ledger_core.v2.users.domain.User;
import com.ledger_core.ledger_core.v2.users.domain.UserStatus;
import com.ledger_core.ledger_core.v2.users.infrastructure.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private final UserRepository users = mock(UserRepository.class);
    private final TenantRepository tenants = mock(TenantRepository.class);
    private final PasswordService passwords = mock(PasswordService.class);
    private final SecurityAuditService audit = mock(SecurityAuditService.class);
    private final MongoTemplate mongoTemplate = mock(MongoTemplate.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final UserService service = new UserService(users, tenants, passwords, audit, mongoTemplate, clock);

    private final Tenant acme = Tenant.create("acme", "Acme", null, null, false, "system", NOW);
    private final Tenant platform = Tenant.create("platform", "Platform", null, null, true, "system", NOW);

    @BeforeEach
    void stubRepositories() {
        when(tenants.findById("acme")).thenReturn(Optional.of(acme));
        when(tenants.findById("platform")).thenReturn(Optional.of(platform));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static AuthenticatedPrincipal caller(String tenant, Role... roles) {
        Set<Role> set = EnumSet.noneOf(Role.class);
        set.addAll(java.util.List.of(roles));
        return new AuthenticatedPrincipal("caller-id", tenant, "caller@" + tenant + ".test", "Caller", set, false, "platform".equals(tenant));
    }

    private User existing(String tenant, Role... roles) {
        Set<Role> set = EnumSet.noneOf(Role.class);
        set.addAll(java.util.List.of(roles));
        User user = User.create(tenant, "person@" + tenant + ".test", "Person", "hash", set, false, "system", NOW);
        when(users.findByIdAndTenantId(user.getId(), tenant)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void generatesATemporaryPasswordWhenNoneIsGiven() {
        when(passwords.generateTemporaryPassword()).thenReturn("Temp1234abcd12");
        when(passwords.hash("Temp1234abcd12")).thenReturn("hashed");

        UserCredentialResponse response = service.create("acme", caller("acme", Role.TENANT_ADMIN),
                new CreateUserRequest("New@Acme.test", "New User", Set.of(Role.VIEWER), null));

        assertEquals("Temp1234abcd12", response.temporaryPassword());
        assertEquals("new@acme.test", response.user().email());
        assertTrue(response.user().mustChangePassword());
    }

    @Test
    void doesNotEchoAnAdministratorChosenPassword() {
        when(passwords.hash("Chosen12345")).thenReturn("hashed");

        UserCredentialResponse response = service.create("acme", caller("acme", Role.TENANT_ADMIN),
                new CreateUserRequest("new@acme.test", "New User", Set.of(Role.VIEWER), "Chosen12345"));

        assertNull(response.temporaryPassword());
        assertTrue(response.user().mustChangePassword());
    }

    @Test
    void rejectsDuplicateEmailInTheSameTenant() {
        when(users.existsByTenantIdAndEmail("acme", "dup@acme.test")).thenReturn(true);
        ApiException thrown = assertThrows(ApiException.class, () -> service.create("acme", caller("acme", Role.TENANT_ADMIN),
                new CreateUserRequest("dup@acme.test", "Dup", Set.of(Role.VIEWER), null)));
        assertEquals(409, thrown.status().value());
        verify(users, never()).save(any());
    }

    @Test
    void platformRolesCannotBeGrantedInOrdinaryTenants() {
        assertThrows(IllegalArgumentException.class, () -> service.create("acme", caller("platform", Role.PLATFORM_ADMIN),
                new CreateUserRequest("x@acme.test", "X", Set.of(Role.PLATFORM_ADMIN), null)));
    }

    @Test
    void tenantRolesCannotBeGrantedInThePlatformTenant() {
        assertThrows(IllegalArgumentException.class, () -> service.create("platform", caller("platform", Role.PLATFORM_ADMIN),
                new CreateUserRequest("x@platform.test", "X", Set.of(Role.VIEWER), null)));
    }

    @Test
    void callersCannotGrantPermissionsTheyDoNotHold() {
        ApiException thrown = assertThrows(ApiException.class, () -> service.create("acme", caller("acme", Role.AUDITOR),
                new CreateUserRequest("x@acme.test", "X", Set.of(Role.ACCOUNTANT), null)));
        assertEquals(403, thrown.status().value());
    }

    @Test
    void platformOperatorsMayCreateTenantAdministrators() {
        when(passwords.generateTemporaryPassword()).thenReturn("Temp1234abcd12");
        when(passwords.hash(anyString())).thenReturn("hashed");

        UserCredentialResponse response = service.create("acme", caller("platform", Role.PLATFORM_ADMIN),
                new CreateUserRequest("boss@acme.test", "Boss", Set.of(Role.TENANT_ADMIN), null));

        assertEquals(Set.of(Role.TENANT_ADMIN), response.user().roles());
    }

    @Test
    void lastActiveAdministratorCannotLoseTheAdminRole() {
        User admin = existing("acme", Role.TENANT_ADMIN);
        when(users.countByTenantIdAndRolesContainingAndStatus("acme", Role.TENANT_ADMIN, UserStatus.ACTIVE)).thenReturn(1L);

        ApiException thrown = assertThrows(ApiException.class,
                () -> service.replaceRoles("acme", admin.getId(), Set.of(Role.VIEWER), caller("acme", Role.TENANT_ADMIN)));
        assertEquals(409, thrown.status().value());
        assertTrue(admin.hasRole(Role.TENANT_ADMIN));
    }

    @Test
    void anAdministratorCanBeDemotedWhenAnotherRemains() {
        User admin = existing("acme", Role.TENANT_ADMIN);
        when(users.countByTenantIdAndRolesContainingAndStatus("acme", Role.TENANT_ADMIN, UserStatus.ACTIVE)).thenReturn(2L);

        UserResponse response = service.replaceRoles("acme", admin.getId(), Set.of(Role.VIEWER), caller("acme", Role.TENANT_ADMIN));
        assertEquals(Set.of(Role.VIEWER), response.roles());
    }

    @Test
    void usersCannotDisableThemselves() {
        User self = existing("acme", Role.TENANT_ADMIN);
        AuthenticatedPrincipal asSelf = new AuthenticatedPrincipal(
                self.getId(), "acme", self.getEmail(), "Person", Set.of(Role.TENANT_ADMIN), false, false);
        assertEquals(409, assertThrows(ApiException.class, () -> service.disable("acme", self.getId(), asSelf)).status().value());
    }

    @Test
    void disablingAUserRevokesTheirSessions() {
        User viewer = existing("acme", Role.VIEWER);
        int before = viewer.getTokenVersion();

        UserResponse response = service.disable("acme", viewer.getId(), caller("acme", Role.TENANT_ADMIN));

        assertEquals(UserStatus.DISABLED, response.status());
        assertEquals(before + 1, viewer.getTokenVersion());
        assertFalse(viewer.isActive());
    }

    @Test
    void unknownUsersAreNotFoundWithinTheTenant() {
        when(users.findByIdAndTenantId("missing", "acme")).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ApiException.class, () -> service.get("acme", "missing")).status().value());
    }
}
