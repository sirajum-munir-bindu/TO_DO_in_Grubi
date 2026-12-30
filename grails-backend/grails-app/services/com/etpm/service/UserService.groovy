package com.etpm.service

import com.etpm.cache.ValkeyCacheService
import com.etpm.config.ValidationUtil
import com.etpm.dto.CreateUserRequest
import com.etpm.dto.UpdateUserRequest
import com.etpm.dto.UpdateUserRolesRequest
import com.etpm.errors.BadRequestException
import com.etpm.errors.ConflictException
import com.etpm.errors.ForbiddenException
import com.etpm.errors.NotFoundException
import com.etpm.model.PagedResult
import com.etpm.model.RoleCodes
import com.etpm.model.UserWithRoles
import com.etpm.repository.AuditRepository
import com.etpm.repository.RefreshTokenRepository
import com.etpm.repository.RoleRepository
import com.etpm.repository.UserRepository
import com.etpm.security.AuthenticatedPrincipal
import com.etpm.security.PasswordHasher
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

@CompileStatic
class UserService {
    static transactional = false

    @Autowired UserRepository userRepository
    @Autowired RoleRepository roleRepository
    @Autowired RefreshTokenRepository refreshTokenRepository
    @Autowired AuditRepository auditRepository
    @Autowired PasswordHasher passwordHasher
    @Autowired ValkeyCacheService valkey

    PagedResult<UserWithRoles> listUsers(
        AuthenticatedPrincipal actor,
        int page,
        int pageSize,
        String search,
        String roleFilter,
        Boolean isActive
    ) {
        int[] pg = ValidationUtil.clampPagination(page, pageSize)
        String excludeSuperAdmin = actor.isSuperAdmin() ? null : RoleCodes.SUPER_ADMIN
        return userRepository.list(pg[0], pg[1], search, roleFilter, isActive, excludeSuperAdmin)
    }

    List<Map<String, Object>> listAssignableMembers() {
        return userRepository.listAssignableEmployees()
    }

    UserWithRoles getUser(AuthenticatedPrincipal actor, UUID id) {
        UserWithRoles user = userRepository.findWithRolesById(id)
        if (user == null) {
            throw new NotFoundException('User not found')
        }
        if (!actor.isSuperAdmin() && user.roles.contains(RoleCodes.SUPER_ADMIN)) {
            throw new ForbiddenException('Cannot view Super Admin account')
        }
        return user
    }

    UserWithRoles createUser(AuthenticatedPrincipal actor, CreateUserRequest req, String clientIp, String userAgent) {
        String email = ValidationUtil.validateEmail(req.email)
        String fullName = ValidationUtil.requireNonBlank(req.fullName, 'fullName', 150)
        ValidationUtil.validatePassword(req.password)

        List<String> roles = normalizeRoles(req.roles)
        if (roles.isEmpty()) {
            throw new BadRequestException('At least one role must be assigned', 'VALIDATION_ERROR')
        }

        Set<String> existing = roleRepository.findExistingRoleCodes(roles)
        List<String> missing = roles.findAll { !existing.contains(it) }
        if (!missing.isEmpty()) {
            throw new BadRequestException("Unknown roles: ${missing.join(', ')}", 'INVALID_ROLE')
        }

        enforceRoleGrantAuthority(actor, roles)

        if (userRepository.findByEmail(email) != null) {
            throw new ConflictException("An account with email ${email} already exists", 'EMAIL_ALREADY_EXISTS')
        }

        String hash = passwordHasher.hash(req.password)
        UserWithRoles created = userRepository.createUser(email, fullName, hash, roles, actor.userId)
        valkey.invalidateGlobalDashboards()
        auditRepository.record(
            actor.userId,
            'USER_CREATED',
            'user',
            created.id,
            [email: created.email, roles: created.roles] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return created
    }

    UserWithRoles updateUser(AuthenticatedPrincipal actor, UUID targetId, UpdateUserRequest req, String clientIp, String userAgent) {
        UserWithRoles target = userRepository.findWithRolesById(targetId)
        if (target == null) {
            throw new NotFoundException('User not found')
        }
        enforceTargetManageAuthority(actor, target)

        String fullName = ValidationUtil.requireNonBlank(req.fullName, 'fullName', 150)
        UserWithRoles updated = userRepository.updateUser(targetId, fullName, req.isActive)

        if (Boolean.FALSE.equals(req.isActive)) {
            refreshTokenRepository.revokeAllForUser(targetId)
        }
        valkey.invalidateUserAuth(targetId)
        auditRepository.record(
            actor.userId,
            'USER_UPDATED',
            'user',
            targetId,
            [fullName: fullName, isActive: updated.isActive] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    UserWithRoles updateRoles(AuthenticatedPrincipal actor, UUID targetId, UpdateUserRolesRequest req, String clientIp, String userAgent) {
        UserWithRoles target = userRepository.findWithRolesById(targetId)
        if (target == null) {
            throw new NotFoundException('User not found')
        }
        enforceTargetManageAuthority(actor, target)

        List<String> roles = normalizeRoles(req.roles)
        if (roles.isEmpty()) {
            throw new BadRequestException('At least one role must be assigned', 'VALIDATION_ERROR')
        }

        Set<String> existing = roleRepository.findExistingRoleCodes(roles)
        List<String> missing = roles.findAll { !existing.contains(it) }
        if (!missing.isEmpty()) {
            throw new BadRequestException("Unknown roles: ${missing.join(', ')}", 'INVALID_ROLE')
        }

        enforceRoleGrantAuthority(actor, roles)

        UserWithRoles updated = userRepository.replaceRoles(targetId, roles, actor.userId)
        valkey.invalidateUserAuth(targetId)
        auditRepository.record(
            actor.userId,
            'USER_ROLES_UPDATED',
            'user',
            targetId,
            [previousRoles: target.roles, newRoles: updated.roles] as Map<String, Object>,
            clientIp,
            userAgent
        )
        return updated
    }

    void deactivateUser(AuthenticatedPrincipal actor, UUID targetId, String clientIp, String userAgent) {
        if (actor.userId == targetId) {
            throw new BadRequestException('You cannot deactivate your own account', 'SELF_DEACTIVATION_FORBIDDEN')
        }
        UserWithRoles target = userRepository.findWithRolesById(targetId)
        if (target == null) {
            throw new NotFoundException('User not found')
        }
        enforceTargetManageAuthority(actor, target)

        userRepository.deactivate(targetId)
        refreshTokenRepository.revokeAllForUser(targetId)
        valkey.invalidateUserAuth(targetId)
        auditRepository.record(
            actor.userId,
            'USER_DEACTIVATED',
            'user',
            targetId,
            [email: target.email] as Map<String, Object>,
            clientIp,
            userAgent
        )
    }

    void deleteUserPermanently(AuthenticatedPrincipal actor, UUID targetId, String clientIp, String userAgent) {
        if (!actor.isSuperAdmin()) {
            throw new ForbiddenException('Only Super Admin can permanently delete user accounts')
        }
        if (actor.userId == targetId) {
            throw new BadRequestException('You cannot delete your own account', 'SELF_DELETE_FORBIDDEN')
        }
        UserWithRoles target = userRepository.findWithRolesById(targetId)
        if (target == null) {
            throw new NotFoundException('User not found')
        }
        if (target.roles.contains(RoleCodes.SUPER_ADMIN)) {
            throw new ForbiddenException('Cannot permanently delete a Super Admin account. Change its role or deactivate it first.')
        }

        String conflictReason = userRepository.permanentDelete(targetId, target.email)
        if (conflictReason != null) {
            throw new ConflictException(conflictReason, 'USER_HAS_RECORDS')
        }
        valkey.invalidateUserAuth(targetId)
        auditRepository.record(
            actor.userId,
            'USER_DELETED',
            'user',
            targetId,
            [email: target.email, fullName: target.fullName] as Map<String, Object>,
            clientIp,
            userAgent
        )
    }

    private static List<String> normalizeRoles(List<String> raw) {
        if (raw == null) return []
        return raw.collect { String r -> (r ?: '').trim().toUpperCase(Locale.ROOT) }
            .findAll { String r -> !r.isEmpty() }
            .unique()
    }

    private static void enforceRoleGrantAuthority(AuthenticatedPrincipal actor, List<String> roles) {
        if (!actor.isSuperAdmin()) {
            List<String> privileged = roles.findAll { it == RoleCodes.SUPER_ADMIN || it == RoleCodes.ADMIN }
            if (!privileged.isEmpty()) {
                throw new ForbiddenException('Only Super Admin can assign Super Admin or Admin roles')
            }
            List<String> disallowed = roles.findAll { it != RoleCodes.PROJECT_MANAGER && it != RoleCodes.EMPLOYEE }
            if (!disallowed.isEmpty()) {
                throw new ForbiddenException("Only Super Admin can assign roles: ${disallowed.join(', ')}")
            }
        }
    }

    private static void enforceTargetManageAuthority(AuthenticatedPrincipal actor, UserWithRoles target) {
        if (!actor.isSuperAdmin() &&
            (target.roles.contains(RoleCodes.SUPER_ADMIN) || target.roles.contains(RoleCodes.ADMIN))) {
            throw new ForbiddenException('Only Super Admin can modify Admin or Super Admin accounts')
        }
    }
}
