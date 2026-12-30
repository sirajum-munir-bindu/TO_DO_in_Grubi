package com.etpm.security

import com.etpm.model.RoleCodes
import groovy.transform.CompileStatic

@CompileStatic
class AuthenticatedPrincipal {
    final UUID userId
    final String email
    final String fullName
    final Set<String> roles
    final Set<String> permissions
    final String tokenJti

    AuthenticatedPrincipal(
        UUID userId,
        String email,
        String fullName,
        Set<String> roles,
        Set<String> permissions,
        String tokenJti
    ) {
        this.userId = userId
        this.email = email
        this.fullName = fullName
        this.roles = Collections.unmodifiableSet(new LinkedHashSet<>(roles ?: []))
        this.permissions = Collections.unmodifiableSet(new LinkedHashSet<>(permissions ?: []))
        this.tokenJti = tokenJti ?: ''
    }

    boolean isSuperAdmin() {
        return roles.contains(RoleCodes.SUPER_ADMIN)
    }

    boolean isAdmin() {
        return roles.contains(RoleCodes.ADMIN)
    }

    boolean isProjectManager() {
        return roles.contains(RoleCodes.PROJECT_MANAGER)
    }

    boolean isEmployee() {
        return roles.contains(RoleCodes.EMPLOYEE)
    }

    boolean hasPermission(String code) {
        return isSuperAdmin() || permissions.contains(code)
    }

    boolean hasAnyRole(Collection<String> allowedRoles) {
        if (isSuperAdmin()) {
            return true
        }
        return roles.any { String r -> allowedRoles.contains(r) }
    }
}
