package com.etpm

import com.etpm.model.Permissions
import com.etpm.model.ProjectStatus
import com.etpm.model.RoleCodes
import com.etpm.model.TaskPriority
import com.etpm.model.TaskStatus
import com.etpm.security.AuthenticatedPrincipal
import spock.lang.Specification

class DomainModelSpec extends Specification {

    def 'TaskStatus allows employees TODO -> DOING -> DONE and DOING -> TODO'() {
        expect:
        TaskStatus.isAllowedTransition(TaskStatus.TODO, TaskStatus.DOING, false)
        TaskStatus.isAllowedTransition(TaskStatus.DOING, TaskStatus.DONE, false)
        TaskStatus.isAllowedTransition(TaskStatus.DOING, TaskStatus.TODO, false)
        TaskStatus.isAllowedTransition(TaskStatus.TODO, TaskStatus.TODO, false)
    }

    def 'TaskStatus prevents employees from skipping TODO -> DONE or reopening DONE tasks'() {
        expect:
        !TaskStatus.isAllowedTransition(TaskStatus.TODO, TaskStatus.DONE, false)
        !TaskStatus.isAllowedTransition(TaskStatus.DONE, TaskStatus.TODO, false)
        !TaskStatus.isAllowedTransition(TaskStatus.DONE, TaskStatus.DOING, false)
    }

    def 'TaskStatus allows project managers to reopen DONE -> TODO but not DONE -> DOING'() {
        expect:
        TaskStatus.isAllowedTransition(TaskStatus.DONE, TaskStatus.TODO, true)
        !TaskStatus.isAllowedTransition(TaskStatus.DONE, TaskStatus.DOING, true)
    }

    def 'AuthenticatedPrincipal always grants permissions to SUPER_ADMIN'() {
        given:
        AuthenticatedPrincipal sa = new AuthenticatedPrincipal(
            UUID.randomUUID(), 'sa@example.com', 'SA', [RoleCodes.SUPER_ADMIN] as Set, [] as Set, 'jti-1'
        )

        expect:
        sa.hasPermission(Permissions.AUDIT_READ)
        sa.hasPermission(Permissions.ROLES_MANAGE)
        sa.hasAnyRole([RoleCodes.ADMIN])
    }

    def 'AuthenticatedPrincipal only grants explicitly assigned permissions to EMPLOYEE'() {
        given:
        AuthenticatedPrincipal emp = new AuthenticatedPrincipal(
            UUID.randomUUID(), 'emp@example.com', 'Emp',
            [RoleCodes.EMPLOYEE] as Set,
            [Permissions.PROJECTS_READ_ASSIGNED, Permissions.TASKS_READ, Permissions.TASKS_UPDATE_STATUS] as Set,
            'jti-2'
        )

        expect:
        emp.hasPermission(Permissions.TASKS_UPDATE_STATUS)
        !emp.hasPermission(Permissions.USERS_READ_ALL)
        !emp.hasPermission(Permissions.PROJECTS_CREATE)
    }

    def 'enum parsers normalize strings case-insensitively'() {
        expect:
        ProjectStatus.fromString('on-hold') == ProjectStatus.ON_HOLD
        ProjectStatus.fromString(' active ') == ProjectStatus.ACTIVE
        TaskPriority.fromString('urgent') == TaskPriority.URGENT
        TaskStatus.fromString('doing') == TaskStatus.DOING
    }
}
