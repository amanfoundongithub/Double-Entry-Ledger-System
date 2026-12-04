package com.ledger_core.ledger_core.v2.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Security settings bound from {@code ledger-core.security.*} and
 * {@code ledger-core.bootstrap.*}.
 *
 * @param jwtSecret        The HMAC secret (at least 32 characters); a random one is used when blank.
 * @param accessTokenTtl   How long an access token stays valid.
 * @param maxFailedLogins  Consecutive failed logins before the account is locked.
 * @param lockDuration     How long a locked account stays locked.
 * @param bootstrap        The initial platform administrator.
 * @author amanfoundongithub
 * @version 2.2.0
 */
@ConfigurationProperties(prefix = "ledger-core.security")
public record SecurityProperties(
        String jwtSecret,
        Duration accessTokenTtl,
        Integer maxFailedLogins,
        Duration lockDuration,
        Bootstrap bootstrap
) {

    public SecurityProperties {
        accessTokenTtl = accessTokenTtl != null ? accessTokenTtl : Duration.ofHours(8);
        maxFailedLogins = maxFailedLogins != null ? maxFailedLogins : 5;
        lockDuration = lockDuration != null ? lockDuration : Duration.ofMinutes(15);
        bootstrap = bootstrap != null ? bootstrap : new Bootstrap(true, null, null);
    }

    /**
     * Settings for creating the first platform administrator.
     *
     * @param enabled       Whether to run the bootstrap at startup.
     * @param adminEmail    The administrator email; defaults to admin@ledger.local.
     * @param adminPassword The administrator password; generated and logged once when blank.
     */
    public record Bootstrap(Boolean enabled, String adminEmail, String adminPassword) {

        public Bootstrap {
            enabled = enabled != null ? enabled : Boolean.TRUE;
            adminEmail = adminEmail != null && !adminEmail.isBlank() ? adminEmail.trim() : "admin@ledger.local";
        }
    }
}
