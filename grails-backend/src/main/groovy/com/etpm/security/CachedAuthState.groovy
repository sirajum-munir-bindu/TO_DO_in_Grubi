package com.etpm.security

import groovy.transform.CompileStatic

@CompileStatic
class CachedAuthState {
    String email
    String fullName
    boolean isActive
    Set<String> roles = new LinkedHashSet<>()
    Set<String> permissions = new LinkedHashSet<>()

    CachedAuthState() {}

    CachedAuthState(String email, String fullName, boolean isActive, Set<String> roles, Set<String> permissions) {
        this.email = email
        this.fullName = fullName
        this.isActive = isActive
        this.roles = roles != null ? new LinkedHashSet<String>(roles) : new LinkedHashSet<String>()
        this.permissions = permissions != null ? new LinkedHashSet<String>(permissions) : new LinkedHashSet<String>()
    }
}
