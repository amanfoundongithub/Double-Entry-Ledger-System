package com.ledger_core.ledger_core.v2.shared.constants;

/**
 * Shared HTTP header names used by the version 2 API.
 *
 * @author amanfoundongithub
 * @version 2.1.0
 */
public class HeaderConstants {

    /** Header containing the tenant identifier. */
    public static final String X_TENANT_ID_KEY = "X-Tenant-ID";

    /** Header containing the user identifier. */
    public static final String X_USER_ID_KEY   = "X-User-ID";

    private HeaderConstants() {
        throw new UnsupportedOperationException("Cannot instantiate this class!");
    }

}
