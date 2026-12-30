package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.controller.BaseApiController
import com.etpm.dto.*
import com.etpm.errors.BadRequestException
import com.etpm.model.PagedResult
import com.etpm.model.Permissions
import com.etpm.model.ProjectMemberRecord
import com.etpm.model.ProjectRecord
import com.etpm.model.RoleCodes
import com.etpm.service.ProjectService
import org.springframework.beans.factory.annotation.Autowired

class ProjectController extends BaseApiController {

    @Autowired ProjectService projectService

    def list() {
        handleApi(request, response) {
            def p = currentPrincipal()
            int page = parseIntParam(params.page?.toString(), 1)
            int pageSize = parseIntParam(params.pageSize?.toString(), 20)
            PagedResult<ProjectRecord> result = projectService.listProjects(
                p, page, pageSize, params.search?.toString(), params.status?.toString(), params.approvalStatus?.toString()
            )
            writeJson(response, 200, ApiEnvelope.paged(result, result.items.collect { ApiEnvelope.projectDto(it) }))
        }
    }

    def getById() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.projectDto(projectService.getProject(p, uuid))))
        }
    }

    def create() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.PROJECTS_CREATE)
            CreateProjectRequest req = parseJsonBody(request, CreateProjectRequest)
            ProjectRecord created = projectService.createProject(p, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 201, ApiEnvelope.ok(ApiEnvelope.projectDto(created)))
        }
    }

    def update() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.PROJECTS_UPDATE)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            UpdateProjectRequest req = parseJsonBody(request, UpdateProjectRequest)
            ProjectRecord updated = projectService.updateProject(p, uuid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.projectDto(updated)))
        }
    }

    def assignManager() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.PROJECTS_ASSIGN_MANAGER)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            AssignManagerRequest req = parseJsonBody(request, AssignManagerRequest)
            if (req.managerId == null) {
                throw new BadRequestException('managerId is required', 'VALIDATION_ERROR')
            }
            ProjectRecord updated = projectService.assignManager(p, uuid, req.managerId, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.projectDto(updated)))
        }
    }

    def listMembers() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            List<ProjectMemberRecord> members = projectService.listMembers(p, uuid)
            writeJson(response, 200, ApiEnvelope.ok(members.collect { ApiEnvelope.projectMemberDto(it) }))
        }
    }

    def addMember() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.PROJECTS_MANAGE_MEMBERS)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            AddProjectMemberRequest req = parseJsonBody(request, AddProjectMemberRequest)
            if (req.userId == null) {
                throw new BadRequestException('userId is required', 'VALIDATION_ERROR')
            }
            List<ProjectMemberRecord> members = projectService.addMember(p, uuid, req.userId, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 201, ApiEnvelope.ok(members.collect { ApiEnvelope.projectMemberDto(it) }))
        }
    }

    def removeMember() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.PROJECTS_MANAGE_MEMBERS)
            UUID pid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            UUID uid = ValidationUtil.parseUuid(params.userId?.toString(), 'userId')
            projectService.removeMember(p, pid, uid, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, [data: [removed: true, projectId: pid.toString(), userId: uid.toString()]])
        }
    }

    def progress() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            writeJson(response, 200, [data: projectService.getProgress(p, uuid)])
        }
    }

    def memberStats() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            writeJson(response, 200, [data: projectService.getMemberStats(p, uuid)])
        }
    }

    def approve() {
        handleApi(request, response) {
            def p = requireRole(RoleCodes.ADMIN)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            ProjectRecord updated = projectService.approveProject(p, uuid, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.projectDto(updated)))
        }
    }

    def reject() {
        handleApi(request, response) {
            def p = requireRole(RoleCodes.ADMIN)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            RejectProjectRequest req = parseJsonBody(request, RejectProjectRequest)
            ProjectRecord updated = projectService.rejectProject(p, uuid, req.reason, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.projectDto(updated)))
        }
    }

    def delete() {
        handleApi(request, response) {
            def p = currentPrincipal()
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'projectId')
            projectService.deleteProject(p, uuid, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, [data: [deleted: true, projectId: uuid.toString()]])
        }
    }
}
