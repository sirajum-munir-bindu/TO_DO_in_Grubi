package com.etpm.dto

import com.etpm.model.*
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic

@CompileStatic
class ApiEnvelope {
    private static final ObjectMapper META_MAPPER = new ObjectMapper()

    static Map<String, Object> ok(Object data) {
        return [data: data] as Map<String, Object>
    }

    static Map<String, Object> paged(PagedResult<?> result, List<?> mappedItems) {
        long totalPages = Math.max(1L, (long) Math.ceil(((double) result.total) / ((double) result.pageSize)))
        return [
            data: mappedItems,
            meta: [
                page      : result.page,
                pageSize  : result.pageSize,
                total     : result.total,
                totalPages: totalPages
            ]
        ] as Map<String, Object>
    }

    static Map<String, Object> userDto(UserWithRoles u) {
        return [
            id         : u.id?.toString(),
            email      : u.email,
            fullName   : u.fullName,
            isActive   : u.isActive,
            roles      : u.roles ?: [],
            permissions: (u.permissions ?: [] as Set<String>).toList().sort(),
            lastLoginAt: u.lastLoginAt?.toString(),
            createdAt  : u.createdAt?.toString(),
            updatedAt  : u.updatedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> authTokenResponse(String accessToken, String tokenType, long expiresInSeconds, UserWithRoles user) {
        return [
            accessToken     : accessToken,
            tokenType       : tokenType,
            expiresInSeconds: expiresInSeconds,
            user            : userDto(user)
        ] as Map<String, Object>
    }

    static Map<String, Object> roleDto(RoleRecord r) {
        return [
            id         : r.id?.toString(),
            code       : r.code,
            name       : r.name,
            description: r.description,
            isSystem   : r.isSystem,
            permissions: r.permissions ?: [],
            createdAt  : r.createdAt?.toString(),
            updatedAt  : r.updatedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> permissionDto(PermissionRecord p) {
        return [
            id         : p.id?.toString(),
            code       : p.code,
            resource   : p.resource,
            action     : p.action,
            description: p.description
        ] as Map<String, Object>
    }

    static Map<String, Object> projectDto(ProjectRecord p) {
        int total = p.todoCount + p.doingCount + p.doneCount
        int pct = total == 0 ? 0 : (int) Math.round((((double) p.doneCount) / ((double) total)) * 100.0d)
        return [
            id             : p.id?.toString(),
            name           : p.name,
            description    : p.description,
            startDate      : p.startDate?.toString(),
            endDate        : p.endDate?.toString(),
            managerId      : p.managerId?.toString(),
            managerName    : p.managerName,
            status         : p.status?.value,
            approvalStatus : p.approvalStatus?.value,
            approvedBy     : p.approvedBy?.toString(),
            approvedByName : p.approvedByName,
            approvedAt     : p.approvedAt?.toString(),
            rejectionReason: p.rejectionReason,
            createdBy      : p.createdBy?.toString(),
            memberCount    : p.memberCount,
            taskCounts     : [
                todo : p.todoCount,
                doing: p.doingCount,
                done : p.doneCount,
                total: total
            ],
            progressPercent: pct,
            createdAt      : p.createdAt?.toString(),
            updatedAt      : p.updatedAt?.toString(),
            archivedAt     : p.archivedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> projectMemberDto(ProjectMemberRecord m) {
        return [
            projectId: m.projectId?.toString(),
            userId   : m.userId?.toString(),
            email    : m.email,
            fullName : m.fullName,
            roles    : m.roles ?: [],
            isActive : m.isActive,
            addedBy  : m.addedBy?.toString(),
            joinedAt : m.joinedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> projectMemberStatDto(ProjectMemberStatRecord s) {
        return [
            userId           : s.userId?.toString(),
            fullName         : s.fullName,
            email            : s.email,
            roles            : s.roles ?: [],
            isActive         : s.isActive,
            todoCount        : s.todoCount,
            doingCount       : s.doingCount,
            doneCount        : s.doneCount,
            pendingCount     : s.pendingCount,
            overdueCount     : s.overdueCount,
            totalTasks       : s.totalTasks,
            completionPercent: s.completionPercent
        ] as Map<String, Object>
    }

    static Map<String, Object> taskDto(TaskRecord t) {
        return [
            id           : t.id?.toString(),
            projectId    : t.projectId?.toString(),
            projectName  : t.projectName,
            title        : t.title,
            description  : t.description,
            assigneeId   : t.assigneeId?.toString(),
            assigneeName : t.assigneeName,
            assigneeEmail: t.assigneeEmail,
            createdBy    : t.createdBy?.toString(),
            createdByName: t.createdByName,
            priority     : t.priority?.value,
            status       : t.status?.value,
            startDate    : t.startDate?.toString(),
            dueDate      : t.dueDate?.toString(),
            completedAt  : t.completedAt?.toString(),
            version      : t.version,
            createdAt    : t.createdAt?.toString(),
            updatedAt    : t.updatedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> taskHistoryDto(TaskHistoryRecord h) {
        return [
            id           : h.id?.toString(),
            taskId       : h.taskId?.toString(),
            projectId    : h.projectId?.toString(),
            changedBy    : h.changedBy?.toString(),
            changedByName: h.changedByName,
            fromStatus   : h.fromStatus,
            toStatus     : h.toStatus,
            note         : h.note,
            changedAt    : h.changedAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> auditLogDto(AuditLogRecord a) {
        Object metadataObj
        try {
            metadataObj = (a.metadataJson != null && !a.metadataJson.isEmpty())
                ? META_MAPPER.readValue(a.metadataJson, Object)
                : [:]
        } catch (Exception ignored) {
            metadataObj = [:]
        }
        return [
            id        : a.id?.toString(),
            actorId   : a.actorId?.toString(),
            actorEmail: a.actorEmail,
            action    : a.action,
            entityType: a.entityType,
            entityId  : a.entityId?.toString(),
            metadata  : metadataObj,
            ipAddress : a.ipAddress,
            userAgent : a.userAgent,
            createdAt : a.createdAt?.toString()
        ] as Map<String, Object>
    }

    static Map<String, Object> systemSettingDto(SystemSettingRecord s) {
        return [
            key        : s.key,
            value      : s.value,
            description: s.description,
            updatedBy  : s.updatedBy?.toString(),
            updatedAt  : s.updatedAt?.toString()
        ] as Map<String, Object>
    }
}
