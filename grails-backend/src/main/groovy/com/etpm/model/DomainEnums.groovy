package com.etpm.model

import groovy.transform.CompileStatic

@CompileStatic
enum ProjectStatus {
    PLANNING('PLANNING'),
    ACTIVE('ACTIVE'),
    ON_HOLD('ON_HOLD'),
    COMPLETED('COMPLETED'),
    ARCHIVED('ARCHIVED')

    final String value

    ProjectStatus(String value) {
        this.value = value
    }

    static ProjectStatus fromString(String raw) {
        if (raw == null) return null
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_')
        return values().find { it.value == norm }
    }
}

@CompileStatic
enum ApprovalStatus {
    PENDING_APPROVAL('PENDING_APPROVAL'),
    APPROVED('APPROVED'),
    REJECTED('REJECTED')

    final String value

    ApprovalStatus(String value) {
        this.value = value
    }

    static ApprovalStatus fromString(String raw) {
        if (raw == null) return null
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_')
        return values().find { it.value == norm }
    }
}

@CompileStatic
enum TaskPriority {
    LOW('LOW'),
    MEDIUM('MEDIUM'),
    HIGH('HIGH'),
    URGENT('URGENT')

    final String value

    TaskPriority(String value) {
        this.value = value
    }

    static TaskPriority fromString(String raw) {
        if (raw == null) return null
        String norm = raw.trim().toUpperCase(Locale.ROOT)
        return values().find { it.value == norm }
    }
}

@CompileStatic
enum TaskStatus {
    TODO('TODO'),
    DOING('DOING'),
    DONE('DONE')

    final String value

    TaskStatus(String value) {
        this.value = value
    }

    static TaskStatus fromString(String raw) {
        if (raw == null) return null
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_')
        return values().find { it.value == norm }
    }

    /**
     * Allowed workflow transitions:
     * - TODO  -> DOING (any eligible assignee, PM, or Super Admin; subject to 1-DOING rule)
     * - DOING -> TODO  (pause/unblock project; assignee, PM, or Super Admin)
     * - DOING -> DONE  (complete task; assignee, PM, or Super Admin)
     * - DONE  -> TODO  (reopen; PM or Super Admin only)
     */
    static boolean isAllowedTransition(TaskStatus from, TaskStatus to, boolean isManagerOrSuperAdmin) {
        if (from == to) return true
        if (from == TODO && to == DOING) return true
        if (from == DOING && to == TODO) return true
        if (from == DOING && to == DONE) return true
        if (from == DONE && to == TODO) return isManagerOrSuperAdmin
        return false
    }
}
