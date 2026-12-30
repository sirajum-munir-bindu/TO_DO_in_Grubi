package com.etpm.service

import com.etpm.cache.ValkeyCacheService
import com.etpm.config.ValidationUtil
import com.etpm.dto.CreateTaskRequest
import com.etpm.dto.UpdateTaskRequest
import com.etpm.dto.UpdateTaskStatusRequest
import com.etpm.errors.BadRequestException
import com.etpm.errors.ForbiddenException
import com.etpm.errors.NotFoundException
import com.etpm.model.*
import com.etpm.repository.ProjectRepository
import com.etpm.repository.TaskRepository
import com.etpm.security.AuthenticatedPrincipal
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

@CompileStatic
class TaskService {
    static transactional = false

    @Autowired TaskRepository taskRepository
    @Autowired ProjectRepository projectRepository
    @Autowired ProjectService projectService
    @Autowired ValkeyCacheService valkey

    List<TaskRecord> listProjectTasks(
        AuthenticatedPrincipal actor,
        UUID projectId,
        String statusRaw,
        String priorityRaw,
        String assigneeIdRaw,
        String search
    ) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        projectService.ensureCanView(actor, project)

        TaskStatus statusOpt = null
        if (statusRaw != null && !statusRaw.trim().isEmpty()) {
            statusOpt = TaskStatus.fromString(statusRaw)
            if (statusOpt == null) {
                throw new BadRequestException("Invalid task status: ${statusRaw}", 'VALIDATION_ERROR')
            }
        }
        TaskPriority priorityOpt = null
        if (priorityRaw != null && !priorityRaw.trim().isEmpty()) {
            priorityOpt = TaskPriority.fromString(priorityRaw)
            if (priorityOpt == null) {
                throw new BadRequestException("Invalid task priority: ${priorityRaw}", 'VALIDATION_ERROR')
            }
        }
        UUID assigneeOpt = (assigneeIdRaw != null && !assigneeIdRaw.trim().isEmpty())
            ? ValidationUtil.parseUuid(assigneeIdRaw, 'assigneeId')
            : null

        return taskRepository.listByProject(projectId, statusOpt, priorityOpt, assigneeOpt, search)
    }

    TaskRecord getTask(AuthenticatedPrincipal actor, UUID taskId) {
        TaskRecord task = taskRepository.findById(taskId)
        if (task == null) {
            throw new NotFoundException('Task not found')
        }
        ProjectRecord project = projectRepository.findById(task.projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        projectService.ensureCanView(actor, project)
        return task
    }

    TaskRecord createTask(AuthenticatedPrincipal actor, UUID projectId, CreateTaskRequest req, String clientIp, String userAgent) {
        ProjectRecord project = projectRepository.findById(projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        if (!(actor.isSuperAdmin() || project.managerId == actor.userId)) {
            throw new ForbiddenException('Only the assigned Project Manager or Super Admin can create tasks for this project')
        }

        String title = ValidationUtil.requireNonBlank(req.title, 'title', 200)
        String desc = req.description == null ? '' : req.description.trim()
        ValidationUtil.validateDateRange(req.startDate, req.dueDate, 'startDate', 'dueDate')

        TaskPriority priority = TaskPriority.MEDIUM
        if (req.priority != null && !req.priority.trim().isEmpty()) {
            priority = TaskPriority.fromString(req.priority)
            if (priority == null) {
                throw new BadRequestException("Invalid task priority: ${req.priority}", 'VALIDATION_ERROR')
            }
        }

        if (req.assigneeId != null && !projectRepository.isMember(projectId, req.assigneeId)) {
            throw new BadRequestException('Task assignee must be a member of this project', 'ASSIGNEE_NOT_MEMBER')
        }

        TaskRecord created = taskRepository.create(
            projectId, title, desc, req.assigneeId, actor.userId,
            priority, req.startDate, req.dueDate, clientIp, userAgent
        )
        List<UUID> affected = req.assigneeId != null ? [req.assigneeId] : []
        valkey.invalidateProject(projectId, project.managerId, affected)
        return created
    }

    TaskRecord updateTask(AuthenticatedPrincipal actor, UUID taskId, UpdateTaskRequest req, String clientIp, String userAgent) {
        TaskRecord existing = taskRepository.findById(taskId)
        if (existing == null) {
            throw new NotFoundException('Task not found')
        }
        ProjectRecord project = projectRepository.findById(existing.projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        if (!(actor.isSuperAdmin() || project.managerId == actor.userId)) {
            throw new ForbiddenException('Only the assigned Project Manager or Super Admin can update task details')
        }

        String title = ValidationUtil.requireNonBlank(req.title, 'title', 200)
        String desc = req.description == null ? '' : req.description.trim()
        ValidationUtil.validateDateRange(req.startDate, req.dueDate, 'startDate', 'dueDate')

        TaskPriority priority = existing.priority
        if (req.priority != null && !req.priority.trim().isEmpty()) {
            priority = TaskPriority.fromString(req.priority)
            if (priority == null) {
                throw new BadRequestException("Invalid task priority: ${req.priority}", 'VALIDATION_ERROR')
            }
        }

        if (req.assigneeId != null && !projectRepository.isMember(existing.projectId, req.assigneeId)) {
            throw new BadRequestException('Task assignee must be a member of this project', 'ASSIGNEE_NOT_MEMBER')
        }

        TaskRecord updated = taskRepository.update(
            taskId, title, desc, req.assigneeId, priority,
            req.startDate, req.dueDate, actor.userId, clientIp, userAgent
        )
        List<UUID> affected = []
        if (existing.assigneeId != null) affected.add(existing.assigneeId)
        if (req.assigneeId != null) affected.add(req.assigneeId)
        valkey.invalidateProject(existing.projectId, project.managerId, affected)
        return updated
    }

    TaskRecord updateTaskStatus(
        AuthenticatedPrincipal actor,
        UUID taskId,
        UpdateTaskStatusRequest req,
        String clientIp,
        String userAgent
    ) {
        TaskRecord existing = taskRepository.findById(taskId)
        if (existing == null) {
            throw new NotFoundException('Task not found')
        }
        ProjectRecord project = projectRepository.findById(existing.projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }

        boolean isManagerOrSuper = actor.isSuperAdmin() || project.managerId == actor.userId
        boolean isAssignedEmployee = project.approvalStatus == ApprovalStatus.APPROVED &&
            existing.assigneeId == actor.userId &&
            projectRepository.isMember(existing.projectId, actor.userId)

        if (!(isManagerOrSuper || isAssignedEmployee)) {
            throw new ForbiddenException('You can only change the status of tasks assigned to you')
        }

        TaskStatus toStatus = TaskStatus.fromString(req.status)
        if (toStatus == null) {
            throw new BadRequestException("Invalid task status: ${req.status}", 'VALIDATION_ERROR')
        }

        String noteOpt = req.note == null ? null : req.note.trim()
        if (noteOpt != null && noteOpt.isEmpty()) noteOpt = null
        if (noteOpt != null && noteOpt.length() > 500) noteOpt = noteOpt.substring(0, 500)

        TaskRecord updated = taskRepository.transitionStatus(
            existing.projectId,
            taskId,
            toStatus,
            req.version,
            noteOpt,
            actor.userId,
            isManagerOrSuper,
            clientIp,
            userAgent
        )
        List<UUID> affected = [actor.userId]
        if (existing.assigneeId != null) affected.add(existing.assigneeId)
        valkey.invalidateProject(existing.projectId, project.managerId, affected)
        return updated
    }

    List<TaskHistoryRecord> getHistory(AuthenticatedPrincipal actor, UUID taskId) {
        TaskRecord task = taskRepository.findById(taskId)
        if (task == null) {
            throw new NotFoundException('Task not found')
        }
        ProjectRecord project = projectRepository.findById(task.projectId)
        if (project == null) {
            throw new NotFoundException('Project not found')
        }
        projectService.ensureCanView(actor, project)
        return taskRepository.listHistory(taskId)
    }
}
