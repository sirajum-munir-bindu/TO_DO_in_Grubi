package com.etpm.model

import groovy.transform.CompileStatic

@CompileStatic
class RoleCodes {
    static final String SUPER_ADMIN = 'SUPER_ADMIN'
    static final String ADMIN = 'ADMIN'
    static final String PROJECT_MANAGER = 'PROJECT_MANAGER'
    static final String EMPLOYEE = 'EMPLOYEE'
    static final Set<String> ALL_SYSTEM = Collections.unmodifiableSet([SUPER_ADMIN, ADMIN, PROJECT_MANAGER, EMPLOYEE] as Set<String>)
}
