package com.etpm.service

import com.etpm.cache.CacheKeys
import com.etpm.cache.ValkeyCacheService
import com.etpm.dto.ApiEnvelope
import com.etpm.model.*
import com.etpm.repository.AuditRepository
import com.etpm.repository.ProjectRepository
import com.etpm.repository.TaskRepository
import com.etpm.repository.UserRepository
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

import java.time.LocalDate

@CompileStatic
class DashboardService {
    static transactional = false

    private static final long GLOBAL_TTL = 60L

    @Autowired UserRepository userRepository
    @Autowired ProjectRepository projectRepository
    @Autowired TaskRepository taskRepository
    @Autowired AuditRepository auditRepository
    @Autowired ValkeyCacheService valkey
    @Autowired ObjectMapper objectMapper

    Map<String, Object> superAdminDashboard() {
        Map<String, Object> cached = getCachedMap(CacheKeys.dashboardSuperAdmin)
        if (cached != null) return cached

        Map<String, Long> taskCounts = taskRepository.countByStatusGlobal()
        List<AuditLogRecord> recentActivity = auditRepository.list(1, 12, null, null, null).items
        Map<String, Object> payload = [
            totalUsers           : userRepository.countAllActive(),
            totalAdmins          : userRepository.countByRoleCode(RoleCodes.ADMIN),
            totalProjectManagers : userRepository.countByRoleCode(RoleCodes.PROJECT_MANAGER),
            totalEmployees       : userRepository.countByRoleCode(RoleCodes.EMPLOYEE),
            totalProjects        : projectRepository.countAll(),
            pendingApprovalsCount: projectRepository.countByApprovalStatus(ApprovalStatus.PENDING_APPROVAL),
            activeProjects       : projectRepository.countByStatus(ProjectStatus.ACTIVE),
            planningProjects     : projectRepository.countByStatus(ProjectStatus.PLANNING),
            completedProjects    : projectRepository.countByStatus(ProjectStatus.COMPLETED),
            taskCounts           : [
                todo : taskCounts.getOrDefault('TODO', 0L),
                doing: taskCounts.getOrDefault('DOING', 0L),
                done : taskCounts.getOrDefault('DONE', 0L)
            ],
            recentActivity       : recentActivity.collect { ApiEnvelope.auditLogDto(it) }
        ] as Map<String, Object>
        valkey.setJson(CacheKeys.dashboardSuperAdmin, payload, GLOBAL_TTL)
        return payload
    }

    Map<String, Object> adminDashboard() {
        Map<String, Object> cached = getCachedMap(CacheKeys.dashboardAdmin)
        if (cached != null) return cached

        List<ProjectRecord> projects = projectRepository.listAllSummaries(15)
        List<ProjectRecord> pending = projectRepository.listPendingApproval()
        Map<String, Object> payload = [
            totalEmployees       : userRepository.countByRoleCode(RoleCodes.EMPLOYEE),
            totalProjectManagers : userRepository.countByRoleCode(RoleCodes.PROJECT_MANAGER),
            totalProjects        : projectRepository.countAll(),
            pendingApprovalsCount: projectRepository.countByApprovalStatus(ApprovalStatus.PENDING_APPROVAL),
            activeProjects       : projectRepository.countByStatus(ProjectStatus.ACTIVE),
            completedProjects    : projectRepository.countByStatus(ProjectStatus.COMPLETED),
            pendingApprovals     : pending.collect { ApiEnvelope.projectDto(it) },
            projects             : projects.collect { ApiEnvelope.projectDto(it) }
        ] as Map<String, Object>
        valkey.setJson(CacheKeys.dashboardAdmin, payload, GLOBAL_TTL)
        return payload
    }

    Map<String, Object> managerDashboard(UUID managerId) {
        String key = CacheKeys.dashboardManager(managerId)
        Map<String, Object> cached = getCachedMap(key)
        if (cached != null) return cached

        List<ProjectRecord> projects = projectRepository.listForManager(managerId)
        Map<String, Long> taskCounts = taskRepository.countByStatusForManager(managerId)
        long todo = taskCounts.getOrDefault('TODO', 0L)
        long doing = taskCounts.getOrDefault('DOING', 0L)
        long done = taskCounts.getOrDefault('DONE', 0L)
        int members = (int) projects.sum(0) { ProjectRecord p -> p.memberCount }
        Map<String, Object> payload = [
            myProjectsCount: projects.size(),
            totalMembers   : members,
            totalTasks     : todo + doing + done,
            todoTasks      : todo,
            doingTasks     : doing,
            doneTasks      : done,
            projects       : projects.collect { ApiEnvelope.projectDto(it) }
        ] as Map<String, Object>
        valkey.setJson(key, payload, GLOBAL_TTL)
        return payload
    }

    Map<String, Object> employeeDashboard(UUID userId) {
        String key = CacheKeys.dashboardEmployee(userId)
        Map<String, Object> cached = getCachedMap(key)
        if (cached != null) return cached

        List<ProjectRecord> projects = projectRepository.listForMember(userId)
        List<TaskRecord> tasks = taskRepository.listAssignedToUser(userId)
        LocalDate today = LocalDate.now()

        List<TaskRecord> upcoming = tasks
            .findAll { TaskRecord t -> t.status != TaskStatus.DONE && t.dueDate != null && !t.dueDate.isBefore(today) }
            .sort { TaskRecord a, TaskRecord b -> a.dueDate <=> b.dueDate }
            .take(8)
        List<TaskRecord> recent = tasks.take(8)

        int todoCount = tasks.count { TaskRecord t -> t.status == TaskStatus.TODO }.intValue()
        int doingCount = tasks.count { TaskRecord t -> t.status == TaskStatus.DOING }.intValue()
        int doneCount = tasks.count { TaskRecord t -> t.status == TaskStatus.DONE }.intValue()

        Map<String, Object> payload = [
            myProjectsCount   : projects.size(),
            assignedTasksCount: tasks.size(),
            pendingCount      : todoCount + doingCount,
            todoCount         : todoCount,
            doingCount        : doingCount,
            doneCount         : doneCount,
            projects          : projects.collect { ApiEnvelope.projectDto(it) },
            upcomingDeadlines : upcoming.collect { ApiEnvelope.taskDto(it) },
            recentlyUpdated   : recent.collect { ApiEnvelope.taskDto(it) }
        ] as Map<String, Object>
        valkey.setJson(key, payload, GLOBAL_TTL)
        return payload
    }

    @SuppressWarnings('unchecked')
    private Map<String, Object> getCachedMap(String key) {
        String raw = valkey.getRaw(key)
        if (raw == null) return null
        try {
            return objectMapper.readValue(raw, Map) as Map<String, Object>
        } catch (Exception ignored) {
            return null
        }
    }
}
