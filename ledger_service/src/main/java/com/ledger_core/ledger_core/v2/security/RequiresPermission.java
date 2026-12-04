package com.ledger_core.ledger_core.v2.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Restricts a v2 endpoint to callers holding all of the listed permissions.
 * A method-level annotation overrides one declared on the controller class.
 * v2 endpoints without any access annotation are denied.
 *
 * @author amanfoundongithub
 * @version 2.2.0
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequiresPermission {

    /**
     * The permissions the caller must hold.
     *
     * @return The required permissions.
     */
    Permission[] value();
}
