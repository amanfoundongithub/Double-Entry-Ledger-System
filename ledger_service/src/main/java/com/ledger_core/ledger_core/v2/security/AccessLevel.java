package com.ledger_core.ledger_core.v2.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a v2 endpoint that needs no specific permission.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface AccessLevel {

    /**
     * The authentication level the endpoint requires.
     *
     * @return The level.
     */
    Level value();

    /** Authentication levels for endpoints without a permission requirement. */
    enum Level {
        /** Reachable without a token, for example login. */
        PUBLIC,
        /** Any signed-in user, even one that must still change a temporary password. */
        SELF_SERVICE,
        /** Any signed-in user whose password is not pending a change. */
        AUTHENTICATED
    }
}
