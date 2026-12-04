package com.ledger_core.ledger_core.v2.security;

import com.ledger_core.ledger_core.v2.tenants.domain.Tenant;
import com.ledger_core.ledger_core.v2.tenants.infrastructure.TenantRepository;
import com.ledger_core.ledger_core.v2.users.api.UserCredentialResponse;
import com.ledger_core.ledger_core.v2.users.application.UserService;
import com.ledger_core.ledger_core.v2.users.infrastructure.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Prepares a fresh or upgraded database for authenticated access: creates the
 * platform organization and its first administrator, and registers tenant IDs
 * that already own ledger data from before organizations existed.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Component
@ConditionalOnProperty(name = "ledger-core.security.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class PlatformBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PlatformBootstrap.class);
    private static final String SYSTEM_ACTOR = "system";
    private static final Pattern TENANT_ID = Pattern.compile("^[a-z0-9][a-z0-9-]{1,38}[a-z0-9]$");

    private final TenantRepository tenants;
    private final UserRepository users;
    private final UserService userService;
    private final MongoTemplate mongoTemplate;
    private final SecurityProperties properties;
    private final Clock clock;

    public PlatformBootstrap(
            TenantRepository tenants, UserRepository users, UserService userService,
            MongoTemplate mongoTemplate, SecurityProperties properties, Clock clock) {
        this.tenants = tenants;
        this.users = users;
        this.userService = userService;
        this.mongoTemplate = mongoTemplate;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        Tenant platform = tenants.findById(Tenant.PLATFORM_ID).orElseGet(() -> tenants.save(
                Tenant.create(Tenant.PLATFORM_ID, "Platform", null, null, true, SYSTEM_ACTOR, clock.instant())));
        createPlatformAdministrator(platform);
        adoptExistingTenants();
    }

    private void createPlatformAdministrator(Tenant platform) {
        if (users.existsByRolesContaining(Role.PLATFORM_ADMIN)) {
            return;
        }
        SecurityProperties.Bootstrap settings = properties.bootstrap();
        boolean configured = settings.adminPassword() != null && !settings.adminPassword().isBlank();
        UserCredentialResponse created = userService.createUser(
                platform, settings.adminEmail(), "Platform Administrator", Set.of(Role.PLATFORM_ADMIN),
                configured ? settings.adminPassword() : null, !configured, SYSTEM_ACTOR);
        if (configured) {
            log.info("Created platform administrator {} in organization '{}'", settings.adminEmail(), Tenant.PLATFORM_ID);
        } else {
            log.warn("Created platform administrator {} in organization '{}' with temporary password: {} "
                            + "(shown once; it must be changed at first sign-in)",
                    settings.adminEmail(), Tenant.PLATFORM_ID, created.temporaryPassword());
        }
    }

    /** Tenant IDs used before organizations existed become organizations without users. */
    private void adoptExistingTenants() {
        for (String tenantId : mongoTemplate.getCollection("accounts_v2").distinct("tenantId", String.class)) {
            if (tenantId == null || tenants.existsById(tenantId)) {
                continue;
            }
            if (!TENANT_ID.matcher(tenantId).matches() || Tenant.PLATFORM_ID.equals(tenantId)) {
                log.warn("Existing tenantId '{}' cannot be registered as an organization; "
                        + "its IDs must be 3-40 lowercase letters, digits or hyphens", tenantId);
                continue;
            }
            tenants.save(Tenant.create(tenantId, tenantId, null, null, false, SYSTEM_ACTOR, clock.instant()));
            log.info("Registered existing tenant '{}' as an organization; create its administrator from the platform console",
                    tenantId);
        }
    }
}
