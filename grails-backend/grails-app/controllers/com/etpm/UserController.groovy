package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.controller.BaseApiController
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.CreateUserRequest
import com.etpm.dto.UpdateUserRequest
import com.etpm.dto.UpdateUserRolesRequest
import com.etpm.errors.ForbiddenException
import com.etpm.model.PagedResult
import com.etpm.model.Permissions
import com.etpm.model.RoleCodes
import com.etpm.model.UserWithRoles
import com.etpm.service.UserService
import org.springframework.beans.factory.annotation.Autowired

class UserController extends BaseApiController {

    @Autowired UserService userService

    def list() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.USERS_READ_ALL)
            int page = parseIntParam(params.page?.toString(), 1)
            int pageSize = parseIntParam(params.pageSize?.toString(), 20)
            Boolean isActive = parseOptionalBooleanParam(params.isActive?.toString())
            PagedResult<UserWithRoles> result = userService.listUsers(
                p, page, pageSize, params.search?.toString(), params.role?.toString(), isActive
            )
            writeJson(response, 200, ApiEnvelope.paged(result, result.items.collect { ApiEnvelope.userDto(it) }))
        }
    }

    def assignableMembers() {
        handleApi(request, response) {
            requirePermission(Permissions.PROJECTS_MANAGE_MEMBERS)
            writeJson(response, 200, [data: userService.listAssignableMembers()])
        }
    }

    def getById() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.USERS_READ_ALL)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'userId')
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.userDto(userService.getUser(p, uuid))))
        }
    }

    def create() {
        handleApi(request, response) {
            def p = currentPrincipal()
            if (!(p.hasPermission(Permissions.USERS_CREATE_ADMIN) ||
                p.hasPermission(Permissions.USERS_CREATE_MANAGER) ||
                p.hasPermission(Permissions.USERS_CREATE_EMPLOYEE))) {
                throw new ForbiddenException('You do not have permission to create users')
            }
            CreateUserRequest req = parseJsonBody(request, CreateUserRequest)
            UserWithRoles created = userService.createUser(p, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 201, ApiEnvelope.ok(ApiEnvelope.userDto(created)))
        }
    }

    def update() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.USERS_UPDATE)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'userId')
            UpdateUserRequest req = parseJsonBody(request, UpdateUserRequest)
            UserWithRoles updated = userService.updateUser(p, uuid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.userDto(updated)))
        }
    }

    def updateRoles() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.USERS_UPDATE)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'userId')
            UpdateUserRolesRequest req = parseJsonBody(request, UpdateUserRolesRequest)
            UserWithRoles updated = userService.updateRoles(p, uuid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.userDto(updated)))
        }
    }

    def deactivate() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.USERS_DEACTIVATE)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'userId')
            userService.deactivateUser(p, uuid, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, [data: [deactivated: true, userId: uuid.toString()]])
        }
    }

    def deletePermanent() {
        handleApi(request, response) {
            def p = requireRole(RoleCodes.SUPER_ADMIN)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'userId')
            userService.deleteUserPermanently(p, uuid, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, [data: [deleted: true, userId: uuid.toString()]])
        }
    }
}
