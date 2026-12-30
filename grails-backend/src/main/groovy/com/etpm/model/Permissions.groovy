package com.etpm.model

import groovy.transform.CompileStatic

@CompileStatic
class Permissions {
    static final String USERS_READ_ALL = 'users:read_all'
    static final String USERS_CREATE_ADMIN = 'users:create_admin'
    static final String USERS_CREATE_MANAGER = 'users:create_manager'
    static final String USERS_CREATE_EMPLOYEE = 'users:create_employee'
    static final String USERS_UPDATE = 'users:update'
    static final String USERS_DEACTIVATE = 'users:deactivate'
    static final String ROLES_READ = 'roles:read'
    static final String ROLES_MANAGE = 'roles:manage'
    static final String SYSTEM_SETTINGS = 'system:settings'
    static final String AUDIT_READ = 'audit:read'
    static final String PROJECTS_READ_ALL = 'projects:read_all'
    static final String PROJECTS_READ_ASSIGNED = 'projects:read_assigned'
    static final String PROJECTS_CREATE = 'projects:create'
    static final String PROJECTS_UPDATE = 'projects:update'
    static final String PROJECTS_ASSIGN_MANAGER = 'projects:assign_manager'
    static final String PROJECTS_MANAGE_MEMBERS = 'projects:manage_members'
    static final String PROJECTS_APPROVE = 'projects:approve'
    static final String TASKS_READ = 'tasks:read'
    static final String TASKS_CREATE = 'tasks:create'
    static final String TASKS_UPDATE = 'tasks:update'
    static final String TASKS_UPDATE_STATUS = 'tasks:update_status'
    static final String DASHBOARD_SUPER_ADMIN = 'dashboard:super_admin'
    static final String DASHBOARD_ADMIN = 'dashboard:admin'
    static final String DASHBOARD_MANAGER = 'dashboard:manager'
    static final String DASHBOARD_EMPLOYEE = 'dashboard:employee'
}
