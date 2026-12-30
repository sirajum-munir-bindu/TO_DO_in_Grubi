package com.etpm.service

import com.etpm.cache.CacheKeys
import com.etpm.cache.ValkeyCacheService
import com.etpm.config.ValidationUtil
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.CreateProjectRequest
import com.etpm.dto.UpdateProjectRequest
import com.etpm.errors.BadRequestException
import com.etpm.errors.ForbiddenException
import com.etpm.errors.NotFoundException
import com.etpm.model.*
import com.etpm.repository.AuditRepository
import com.etpm.repository.ProjectRepository
import com.etpm.repository.UserRepository
import com.etpm.security.AuthenticatedPrincipal
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

@CompileStatic
class ProjectService {
    static transactional = false

    private static final long MEMBERS_CACHE_TTL = 300L
    private static final long SUMMARY_CACHE_TTL = 120L

    @Autowired ProjectRepository projectRepository
    @Autowired UserRepository userRepository
    @Autowired AuditRepository auditRepository
    @Autowired ValkeyCacheService valkey

    void ensureCanView(AuthenticatedPrincipal actor, ProjectRecord project) {
        boolean isPrivileged = actor.isSuperAdmin() || actor.isAdmin() || project.managerId == actor.userId
        boolean isApprovedMember = project.approvalStatus == ApprovalStatus.APPROVED &&
            projectRepository.isMember(project.id, actor.userId)
        if (!(isPrivileged || isApprovedMember)) {
            if (project.approvalStatus != ApprovalStatus.APPROVED && projectRepository.isMember(project.id, actor.userId)) {
                throw new ForbiddenException('This project is waiting for Admin approval before members can access it.')
            }
            throw new ForbiddenException('You do not have access to this project')
        }
    }

    void ensureCanManage(AuthenticatedPrincipal actor, ProjectRecord project) {
        boolean allowed = actor.isSuperAdmin() || actor.isAdmin() || project.managerId == actor.userId
        if (!allowed) {
            throw new ForbiddenException('You are not authorized to manage this project')
        }
    }

    PagedResult<ProjectRecord> listProjects(
        AuthenticatedPrincipal actor,
        int page,
        int pageSize,
        String search,
        String statusRaw,
        String approvalStatusRaw = null
    ) {
        int[] pg = ValidationUtil.clampPagination(page, pageSize)
        ProjectStatus statusOpt = null
        if (statusRaw != null && !statusRaw.trim().isEmpty()) {
            statusOpt = ProjectStatus.fromString(statusRaw)
            if (statusOpt == null) {
                throw new BadRequestException("Invalid project status: ${statusRaw}", 'VALIDATION_ERROR')
            }
        }
        ApprovalStatus approvalOpt = null
        if (approvalStatusRaw != null && !approvalStatusRaw.trim().isEmpty()) {
            approvalOpt = ApprovalStatus.fromString(approvalStatusRaw)
            if (approvalOpt == null) {
                throw new BadRequestException("Invalid approval status: ${approvalStatusRaw}", 'VALIDATION_ERROR')
            }
        }

        if (actor.isSuperAdmin() || actor.isAdmin()) {
            return projectRepository.list(pg[0], pg[1], search, statusOpt, null, null, approvalOpt, false)
        } else if (actor.isProjectManager()) {
            return projectRepository.list(pg[0], pg[1], search, statusOpt, actor.userId, actor.userId, approvalOpt, true)
        } else {
            return projectRepository.list(pg[0], pg[1], search, statusOpt, null, actor.userId, ApprovalStatus.APPROVED, true)
        }
    }

    ProjectRecord getProject(AuthenticatedPrincipal actor, UUID id) {
        ProjectRecord project = projectRepository.findById(id)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanView(actor, project)
        valkey.setJson(CacheKeys.projectSummary(id), ApiEnvelope.projectDto(project), SUMMARY_CACHE_TTL)
        return project
    }

    ProjectRecord createProject(AuthenticatedPrincipal actor, CreateProjectRequest req, String clientIp, String userAgent) {
        String name = ValidationUtil.requireNonBlank(req.name, 'name', 180)
        String desc = req.description == null ? '' : req.description.trim()
        ValidationUtil.validateDateRange(req.startDate, req.endDate, 'startDate', 'endDate')

        ProjectStatus status = ProjectStatus.PLANNING
        if (req.status != null && !req.status.trim().isEmpty()) {
            status = ProjectStatus.fromString(req.status)
            if (status == null) {
                throw new BadRequestException("Invalid project status: ${req.status}", 'VALIDATION_ERROR')
            }
        }

        boolean isAdminOrSuper = actor.isSuperAdmin() || actor.isAdmin()
        UUID managerId = null
        if (isAdminOrSuper) {
            if (req.managerId != null) {
                UserWithRoles mgr = userRepository.findWithRolesById(req.managerId)
                if (mgr == null) {
                    throw new BadRequestException('Selected project manager does not exist', 'INVALID_MANAGER')
                }
                if (!mgr.isActive) {
                    throw new BadRequestException('Selected project manager is inactive', 'INVALID_MANAGER')
                }
                managerId = req.managerId
            }
        } else {
            managerId = actor.userId
        }

        ApprovalStatus approvalStatus = isAdminOrSuper ? ApprovalStatus.APPROVED : ApprovalStatus.PENDING_APPROVAL
        UUID approvedBy = isAdminOrSuper ? actor.userId : null
        List<UUID> initialMembers = (req.memberIds ?: []).findAll { it != null }.unique()

        ProjectRecord created = projectRepository.create(
            name, desc, req.startDate, req.endDate, managerId, status, actor.userId,
            approvalStatus, approvedBy, initialMembers
        )
        valkey.invalidateProject(created.id, created.managerId, initialMembers)
        auditRepository.record(
            actor.userId,
            'PROJECT_CREATED',
            'project',
            created.id,
            [
                name          : created.name,
                managerId     : created.managerId?.toString(),
                approvalStatus: created.approvalStatus.value,
                initialMembers: initialMembers.size()
            ] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return created
    }

    ProjectRecord approveProject(AuthenticatedPrincipal actor, UUID projectId, String clientIp, String userAgent) {
        ProjectRecord existing = projectRepository.findById(projectId)
        if (existing == null) {
            throw new NotFoundException('Project not found')
        }
        ProjectRecord updated = projectRepository.approve(projectId, actor.userId)
        List<UUID> members = projectRepository.listMembers(projectId).collect { it.userId }
        valkey.invalidateProject(projectId, updated.managerId, members)
        auditRepository.record(
            actor.userId,
            'PROJECT_APPROVED',
            'project',
            projectId,
            [name: existing.name, previousApprovalStatus: existing.approvalStatus.value] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    ProjectRecord rejectProject(AuthenticatedPrincipal actor, UUID projectId, String reasonOpt, String clientIp, String userAgent) {
        ProjectRecord existing = projectRepository.findById(projectId)
        if (existing == null) {
            throw new NotFoundException('Project not found')
        }
        String cleanReason = reasonOpt == null ? null : reasonOpt.trim()
        if (cleanReason != null && cleanReason.isEmpty()) cleanReason = null
        if (cleanReason != null && cleanReason.length() > 500) cleanReason = cleanReason.substring(0, 500)

        ProjectRecord updated = projectRepository.reject(projectId, actor.userId, cleanReason)
        List<UUID> members = projectRepository.listMembers(projectId).collect { it.userId }
        valkey.invalidateProject(projectId, updated.managerId, members)
        auditRepository.record(
            actor.userId,
            'PROJECT_REJECTED',
            'project',
            projectId,
            [name: existing.name, reason: cleanReason ?: ''] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    ProjectRecord updateProject(AuthenticatedPrincipal actor, UUID id, UpdateProjectRequest req, String clientIp, String userAgent) {
        ProjectRecord existing = projectRepository.findById(id)
        if (existing == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanManage(actor, existing)

        String name = ValidationUtil.requireNonBlank(req.name, 'name', 180)
        String desc = req.description == null ? '' : req.description.trim()
        ValidationUtil.validateDateRange(req.startDate, req.endDate, 'startDate', 'endDate')

        ProjectStatus status = existing.status
        if (req.status != null && !req.status.trim().isEmpty()) {
            status = ProjectStatus.fromString(req.status)
            if (status == null) {
                throw new BadRequestException("Invalid project status: ${req.status}", 'VALIDATION_ERROR')
            }
        }

        ProjectRecord updated = projectRepository.update(id, name, desc, req.startDate, req.endDate, status)
        List<UUID> memberIds = projectRepository.listMembers(id).collect { it.userId }
        valkey.invalidateProject(id, updated.managerId, memberIds)
        auditRepository.record(
            actor.userId,
            'PROJECT_UPDATED',
            'project',
            id,
            [name: updated.name, status: updated.status.value] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    ProjectRecord assignManager(AuthenticatedPrincipal actor, UUID projectId, UUID managerId, String clientIp, String userAgent) {
        ProjectRecord existing = projectRepository.findById(projectId)
        if (existing == null) {
            throw new NotFoundException('Project not found')
        }
        UserWithRoles mgr = userRepository.findWithRolesById(managerId)
        if (mgr == null) {
            throw new NotFoundException('Manager user not found')
        }
        if (!mgr.isActive) {
            throw new BadRequestException('Cannot assign an inactive user as project manager', 'INVALID_MANAGER')
        }
        if (!(mgr.roles.contains(RoleCodes.PROJECT_MANAGER) || mgr.roles.contains(RoleCodes.ADMIN) || mgr.roles.contains(RoleCodes.SUPER_ADMIN))) {
            throw new BadRequestException('User must hold PROJECT_MANAGER role (or higher)', 'INVALID_MANAGER')
        }

        ProjectRecord updated = projectRepository.assignManager(projectId, managerId)
        if (existing.managerId != null) {
            valkey.delete(CacheKeys.dashboardManager(existing.managerId))
        }
        valkey.invalidateProject(projectId, managerId)
        auditRepository.record(
            actor.userId,
            'PROJECT_MANAGER_ASSIGNED',
            'project',
            projectId,
            [previousManagerId: existing.managerId?.toString(), managerId: managerId.toString()] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    List<ProjectMemberRecord> listMembers(AuthenticatedPrincipal actor, UUID projectId) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanView(actor, project)
        return projectRepository.listMembers(projectId)
    }

    List<ProjectMemberRecord> addMember(AuthenticatedPrincipal actor, UUID projectId, UUID userId, String clientIp, String userAgent) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanManage(actor, project)

        UserWithRoles user = userRepository.findWithRolesById(userId)
        if (user == null) {
            throw new NotFoundException('User not found')
        }
        if (!user.isActive) {
            throw new BadRequestException('Cannot add an inactive user to a project', 'USER_INACTIVE')
        }

        projectRepository.addMember(projectId, userId, actor.userId)
        valkey.invalidateProject(projectId, project.managerId, [userId])
        List<ProjectMemberRecord> members = projectRepository.listMembers(projectId)
        valkey.setJson(CacheKeys.projectMembers(projectId), members.collect { ApiEnvelope.projectMemberDto(it) }, MEMBERS_CACHE_TTL)
        auditRepository.record(
            actor.userId,
            'PROJECT_MEMBER_ADDED',
            'project',
            projectId,
            [userId: userId.toString(), email: user.email] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return members
    }

    void removeMember(AuthenticatedPrincipal actor, UUID projectId, UUID userId, String clientIp, String userAgent) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanManage(actor, project)

        projectRepository.removeMember(projectId, userId)
        valkey.invalidateProject(projectId, project.managerId, [userId])
        auditRepository.record(
            actor.userId,
            'PROJECT_MEMBER_REMOVED',
            'project',
            projectId,
            [userId: userId.toString()] as Map<String, Object>,
            clientIp,
            userAgent
        )
    }

    Map<String, Object> getProgress(AuthenticatedPrincipal actor, UUID projectId) {
        ProjectRecord p = getProject(actor, projectId)
        int total = p.todoCount + p.doingCount + p.doneCount
        int pct = total == 0 ? 0 : (int) Math.round((((double) p.doneCount) / ((double) total)) * 100.0d)
        return [
            projectId      : p.id.toString(),
            projectName    : p.name,
            status         : p.status.value,
            memberCount    : p.memberCount,
            todoCount      : p.todoCount,
            doingCount     : p.doingCount,
            doneCount      : p.doneCount,
            totalTasks     : total,
            progressPercent: pct
        ] as Map<String, Object>
    }

    Map<String, Object> getMemberStats(AuthenticatedPrincipal actor, UUID projectId) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanManage(actor, project)
        Map<String, Object> statsData = projectRepository.getMemberStats(projectId)
        List<ProjectMemberStatRecord> members = (List<ProjectMemberStatRecord>) statsData.get('members')
        return [
            projectId      : project.id.toString(),
            projectName    : project.name,
            unassignedTasks: statsData.get('unassignedTasks'),
            members        : members.collect { ApiEnvelope.projectMemberStatDto(it) }
        ] as Map<String, Object>
    }

    void deleteProject(AuthenticatedPrincipal actor, UUID projectId, String clientIp, String userAgent) {
        ProjectRecord existing = projectRepository.findById(projectId)
        if (existing == null) {
            throw new NotFoundException('Project not found')
        }
        ensureCanManage(actor, existing)

        List<UUID> memberIds = projectRepository.listMembers(projectId).collect { it.userId }
        Map<String, Integer> deleted = projectRepository.deleteProject(projectId)
        valkey.invalidateProject(projectId, existing.managerId, memberIds)
        auditRepository.record(
            actor.userId,
            'PROJECT_DELETED',
            'project',
            projectId,
            [
                name          : existing.name,
                deletedTasks  : deleted.get('deletedTasks'),
                deletedMembers: deleted.get('deletedMembers')
            ] as Map<String, Object>,
            clientIp,
            userAgent
        )
    }
}
