package com.etpm

import com.etpm.config.ValidationUtil
import com.etpm.controller.BaseApiController
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.CreateRoleRequest
import com.etpm.dto.UpdateRoleRequest
import com.etpm.model.Permissions
import com.etpm.model.RoleRecord
import com.etpm.service.RoleService
import org.springframework.beans.factory.annotation.Autowired

class RoleController extends BaseApiController {

    @Autowired RoleService roleService

    def list() {
        handleApi(request, response) {
            requirePermission(Permissions.ROLES_READ)
            writeJson(response, 200, ApiEnvelope.ok(roleService.listRoles().collect { ApiEnvelope.roleDto(it) }))
        }
    }

    def listPermissions() {
        handleApi(request, response) {
            requirePermission(Permissions.ROLES_READ)
            writeJson(response, 200, ApiEnvelope.ok(roleService.listPermissions().collect { ApiEnvelope.permissionDto(it) }))
        }
    }

    def create() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.ROLES_MANAGE)
            CreateRoleRequest req = parseJsonBody(request, CreateRoleRequest)
            RoleRecord created = roleService.createRole(p, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 201, ApiEnvelope.ok(ApiEnvelope.roleDto(created)))
        }
    }

    def update() {
        handleApi(request, response) {
            def p = requirePermission(Permissions.ROLES_MANAGE)
            UUID uuid = ValidationUtil.parseUuid(params.id?.toString(), 'roleId')
            UpdateRoleRequest req = parseJsonBody(request, UpdateRoleRequest)
            RoleRecord updated = roleService.updateRole(p, uuid, req, request.remoteAddr, extractUserAgent(request))
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.roleDto(updated)))
        }
    }
}
