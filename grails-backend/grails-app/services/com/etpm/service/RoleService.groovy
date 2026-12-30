package com.etpm.service

import com.etpm.cache.ValkeyCacheService
import com.etpm.config.ValidationUtil
import com.etpm.dto.CreateRoleRequest
import com.etpm.dto.UpdateRoleRequest
import com.etpm.errors.BadRequestException
import com.etpm.errors.ConflictException
import com.etpm.errors.NotFoundException
import com.etpm.model.PermissionRecord
import com.etpm.model.RoleCodes
import com.etpm.model.RoleRecord
import com.etpm.repository.AuditRepository
import com.etpm.repository.RoleRepository
import com.etpm.security.AuthenticatedPrincipal
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

@CompileStatic
class RoleService {
    static transactional = false

    @Autowired RoleRepository roleRepository
    @Autowired AuditRepository auditRepository
    @Autowired ValkeyCacheService valkey

    List<RoleRecord> listRoles() {
        return roleRepository.listRoles()
    }

    List<PermissionRecord> listPermissions() {
        return roleRepository.listPermissions()
    }

    RoleRecord createRole(AuthenticatedPrincipal actor, CreateRoleRequest req, String clientIp, String userAgent) {
        String code = ValidationUtil.requireNonBlank(req.code, 'code', 64)
            .toUpperCase(Locale.ROOT)
            .replaceAll('[^A-Z0-9_]', '_')
        String name = ValidationUtil.requireNonBlank(req.name, 'name', 120)
        List<String> perms = validatePermissionCodes(req.permissionCodes)

        if (!roleRepository.findExistingRoleCodes([code]).isEmpty()) {
            throw new ConflictException("Role code ${code} already exists", 'ROLE_EXISTS')
        }

        String desc = (req.description?.trim()) ?: null
        RoleRecord created = roleRepository.createRole(code, name, desc, perms)
        auditRepository.record(
            actor.userId,
            'ROLE_CREATED',
            'role',
            created.id,
            [code: created.code, permissions: created.permissions] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return created
    }

    RoleRecord updateRole(AuthenticatedPrincipal actor, UUID id, UpdateRoleRequest req, String clientIp, String userAgent) {
        RoleRecord existing = roleRepository.findRoleById(id)
        if (existing == null) {
            throw new NotFoundException('Role not found')
        }
        String name = ValidationUtil.requireNonBlank(req.name, 'name', 120)
        List<String> perms = validatePermissionCodes(req.permissionCodes)

        if (existing.code == RoleCodes.SUPER_ADMIN) {
            Set<String> allPerms = roleRepository.listPermissions().collect { it.code } as Set<String>
            if ((perms as Set<String>) != allPerms) {
                throw new BadRequestException('SUPER_ADMIN role must retain all system permissions', 'SUPER_ADMIN_IMMUTABLE')
            }
        }

        String desc = (req.description?.trim()) ?: null
        Map<String, Object> result = roleRepository.updateRole(id, name, desc, perms)
        RoleRecord updated = (RoleRecord) result.get('role')
        List<UUID> affectedUsers = (List<UUID>) result.get('affectedUserIds')
        affectedUsers?.each { UUID uid -> valkey.invalidateUserAuth(uid) }

        auditRepository.record(
            actor.userId,
            'ROLE_UPDATED',
            'role',
            id,
            [code: updated.code, permissions: updated.permissions] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    private List<String> validatePermissionCodes(List<String> raw) {
        List<String> codes = (raw ?: [])
            .collect { String c -> (c ?: '').trim() }
            .findAll { String c -> !c.isEmpty() }
            .unique()
        if (!codes.isEmpty()) {
            Set<String> valid = roleRepository.findExistingPermissionCodes(codes)
            List<String> invalid = codes.findAll { !valid.contains(it) }
            if (!invalid.isEmpty()) {
                throw new BadRequestException("Unknown permissions: ${invalid.join(', ')}", 'INVALID_PERMISSION')
            }
        }
        return codes
    }
}
