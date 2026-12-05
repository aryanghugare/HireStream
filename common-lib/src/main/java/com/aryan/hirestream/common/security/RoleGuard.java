package com.aryan.hirestream.common.security;

import com.aryan.hirestream.common.enums.UserRole;
import com.aryan.hirestream.common.exception.ForbiddenException;

import java.util.Arrays;

/**
 * Role checks inside services, using the X-User-Role header set by the gateway
 * (the gateway already verified the JWT and stripped any client-sent X-User-* headers).
 */
public final class RoleGuard {

    private RoleGuard() {
    }

    public static void require(String actualRole, UserRole... allowed) {
        boolean ok = Arrays.stream(allowed).anyMatch(r -> r.name().equals(actualRole));
        if (!ok) {
            throw new ForbiddenException("This action requires role " + Arrays.toString(allowed));
        }
    }
}
