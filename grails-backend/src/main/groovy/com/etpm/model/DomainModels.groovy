package com.etpm.model

import groovy.transform.CompileStatic

import java.time.Instant
import java.time.LocalDate

@CompileStatic
class UserRecord {
    UUID id
    String email
    String fullName
    String passwordHash
    boolean isActive
    Instant lastLoginAt
    Instant createdAt
    Instant updatedAt
    Instant deletedAt
}

@CompileStatic
class UserWithRoles {
    UUID id
    String email
    String fullName
    boolean isActive
    List<String> roles = []
    Set<String> permissions = new LinkedHashSet<>()
    Instant lastLoginAt
    Instant createdAt
    Instant updatedAt
}

@CompileStatic
class RoleRecord {
    UUID id
    String code
    String name
    String description
    boolean isSystem
    List<String> permissions = []
    Instant createdAt
    Instant updatedAt
}

@CompileStatic
class PermissionRecord {
    UUID id
    String code
    String resource
    String action
    String description
}

@CompileStatic
class ProjectRecord {
    UUID id
    String name
    String description
    LocalDate startDate
    LocalDate endDate
    UUID managerId
    String managerName
    ProjectStatus status
    ApprovalStatus approvalStatus
    UUID approvedBy
    String approvedByName
    Instant approvedAt
    String rejectionReason
    UUID createdBy
    int memberCount
    int todoCount
    int doingCount
    int doneCount
    Instant createdAt
    Instant updatedAt
    Instant archivedAt
}

@CompileStatic
class ProjectMemberRecord {
    UUID projectId
    UUID userId
    String email
    String fullName
    List<String> roles = []
    boolean isActive
    UUID addedBy
    Instant joinedAt
}

@CompileStatic
class ProjectMemberStatRecord {
    UUID userId
    String fullName
    String email
    List<String> roles = []
    boolean isActive
    int todoCount
    int doingCount
    int doneCount
    int pendingCount
    int overdueCount
    int totalTasks
    int completionPercent
}

@CompileStatic
class TaskRecord {
    UUID id
    UUID projectId
    String projectName
    String title
    String description
    UUID assigneeId
    String assigneeName
    String assigneeEmail
    UUID createdBy
    String createdByName
    TaskPriority priority
    TaskStatus status
    LocalDate startDate
    LocalDate dueDate
    Instant completedAt
    int version
    Instant createdAt
    Instant updatedAt
}

@CompileStatic
class TaskHistoryRecord {
    UUID id
    UUID taskId
    UUID projectId
    UUID changedBy
    String changedByName
    String fromStatus
    String toStatus
    String note
    Instant changedAt
}

@CompileStatic
class AuditLogRecord {
    UUID id
    UUID actorId
    String actorEmail
    String action
    String entityType
    UUID entityId
    String metadataJson
    String ipAddress
    String userAgent
    Instant createdAt
}

@CompileStatic
class SystemSettingRecord {
    String key
    String value
    String description
    UUID updatedBy
    Instant updatedAt
}

@CompileStatic
class RefreshTokenRecord {
    UUID id
    UUID userId
    UUID familyId
    String tokenHash
    Instant expiresAt
    Instant revokedAt
    UUID replacedBy
}

@CompileStatic
class PagedResult<T> {
    final List<T> items
    final int page
    final int pageSize
    final long total

    PagedResult(List<T> items, int page, int pageSize, long total) {
        this.items = items ?: []
        this.page = page
        this.pageSize = pageSize
        this.total = total
    }
}
