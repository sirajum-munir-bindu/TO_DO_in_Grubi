package com.etpm.service

import com.etpm.cache.CacheKeys
import com.etpm.cache.ValkeyCacheService
import com.etpm.config.AppConfig
import com.etpm.config.ValidationUtil
import com.etpm.dto.ApiEnvelope
import com.etpm.errors.BadRequestException
import com.etpm.errors.UnauthorizedException
import com.etpm.model.RefreshTokenRecord
import com.etpm.model.UserRecord
import com.etpm.model.UserWithRoles
import com.etpm.repository.AuditRepository
import com.etpm.repository.RefreshTokenRepository
import com.etpm.repository.UserRepository
import com.etpm.security.JwtService
import com.etpm.security.PasswordHasher
import com.etpm.security.RateLimiter
import groovy.transform.CompileStatic
import org.springframework.beans.factory.annotation.Autowired

import java.time.Instant
import java.time.temporal.ChronoUnit

@CompileStatic
class AuthService {
    static transactional = false

    @Autowired AppConfig appConfig
    @Autowired UserRepository userRepository
    @Autowired RefreshTokenRepository refreshTokenRepository
    @Autowired AuditRepository auditRepository
    @Autowired PasswordHasher passwordHasher
    @Autowired JwtService jwtService
    @Autowired RateLimiter rateLimiter
    @Autowired ValkeyCacheService valkey

    LoginOutcome login(String rawEmail, String password, String clientIp, String userAgent) {
        rateLimiter.checkAuthAttempt(clientIp)
        String email = ValidationUtil.validateEmail(rawEmail)
        if (password == null || password.isEmpty()) {
            throw new BadRequestException('Password is required', 'VALIDATION_ERROR')
        }

        UserRecord user = userRepository.findByEmail(email)
        if (user == null) {
            auditRepository.record(null, 'AUTH_LOGIN_FAILED', 'user', null, [email: email, reason: 'unknown_user'] as Map<String, Object>, clientIp, userAgent)
            throw new UnauthorizedException('Invalid email or password', 'INVALID_CREDENTIALS')
        }

        if (!user.isActive) {
            auditRepository.record(user.id, 'AUTH_LOGIN_FAILED', 'user', user.id, [reason: 'inactive'] as Map<String, Object>, clientIp, userAgent)
            throw new UnauthorizedException('Account is deactivated. Contact an administrator.', 'ACCOUNT_DEACTIVATED')
        }

        if (!passwordHasher.verify(user.passwordHash, password)) {
            auditRepository.record(user.id, 'AUTH_LOGIN_FAILED', 'user', user.id, [reason: 'bad_password'] as Map<String, Object>, clientIp, userAgent)
            throw new UnauthorizedException('Invalid email or password', 'INVALID_CREDENTIALS')
        }

        Map<String, Object> rp = userRepository.getRolesAndPermissions(user.id)
        List<String> roles = (List<String>) rp.get('roles')
        Set<String> perms = (Set<String>) rp.get('permissions')
        JwtService.GeneratedAccessToken access = jwtService.generateAccessToken(user.id, user.email, user.fullName, roles)

        String rawRefresh = jwtService.generateOpaqueRefreshToken()
        String refreshHash = jwtService.sha256Hex(rawRefresh)
        UUID familyId = UUID.randomUUID()
        Instant expiresAt = Instant.now().plus((long) appConfig.auth.refreshTokenTtlDays, ChronoUnit.DAYS)

        refreshTokenRepository.create(user.id, familyId, refreshHash, expiresAt, clientIp, userAgent)
        userRepository.recordLastLogin(user.id)
        auditRepository.record(user.id, 'AUTH_LOGIN_SUCCESS', 'user', user.id, [email: user.email] as Map<String, Object>, clientIp, userAgent)

        UserWithRoles userDto = new UserWithRoles(
            id         : user.id,
            email      : user.email,
            fullName   : user.fullName,
            isActive   : user.isActive,
            roles      : roles,
            permissions: perms,
            lastLoginAt: Instant.now(),
            createdAt  : user.createdAt,
            updatedAt  : user.updatedAt
        )
        return new LoginOutcome(
            ApiEnvelope.authTokenResponse(access.token, 'Bearer', access.expiresInSeconds, userDto),
            rawRefresh
        )
    }

    LoginOutcome refresh(String rawRefreshOpt, String clientIp, String userAgent) {
        String rawRefresh = rawRefreshOpt == null ? '' : rawRefreshOpt.trim()
        if (rawRefresh.isEmpty()) {
            throw new UnauthorizedException('Refresh token is missing', 'MISSING_REFRESH_TOKEN')
        }
        String hash = jwtService.sha256Hex(rawRefresh)
        RefreshTokenRecord stored = refreshTokenRepository.findByHash(hash)
        if (stored == null) {
            throw new UnauthorizedException('Invalid refresh token', 'INVALID_REFRESH_TOKEN')
        }

        // Reuse detection: replay of revoked token revokes entire family
        if (stored.revokedAt != null) {
            refreshTokenRepository.revokeFamily(stored.familyId)
            auditRepository.record(stored.userId, 'AUTH_REFRESH_REUSE_DETECTED', 'refresh_token', stored.id, [familyId: stored.familyId.toString()] as Map<String, Object>, clientIp, userAgent)
            throw new UnauthorizedException('Refresh token reuse detected. Please log in again.', 'TOKEN_REUSE')
        }

        if (stored.expiresAt.isBefore(Instant.now())) {
            refreshTokenRepository.revokeFamily(stored.familyId)
            throw new UnauthorizedException('Refresh token has expired', 'REFRESH_TOKEN_EXPIRED')
        }

        UserWithRoles user = userRepository.findWithRolesById(stored.userId)
        if (user == null) {
            throw new UnauthorizedException('Account not found', 'ACCOUNT_NOT_FOUND')
        }
        if (!user.isActive) {
            refreshTokenRepository.revokeAllForUser(user.id)
            throw new UnauthorizedException('Account is deactivated', 'ACCOUNT_DEACTIVATED')
        }

        String newRawRefresh = jwtService.generateOpaqueRefreshToken()
        String newHash = jwtService.sha256Hex(newRawRefresh)
        Instant newExpiresAt = Instant.now().plus((long) appConfig.auth.refreshTokenTtlDays, ChronoUnit.DAYS)

        refreshTokenRepository.rotate(stored.id, user.id, stored.familyId, newHash, newExpiresAt, clientIp, userAgent)
        JwtService.GeneratedAccessToken access = jwtService.generateAccessToken(user.id, user.email, user.fullName, user.roles)
        return new LoginOutcome(
            ApiEnvelope.authTokenResponse(access.token, 'Bearer', access.expiresInSeconds, user),
            newRawRefresh
        )
    }

    void logout(String rawRefreshOpt, String accessJtiOpt, UUID actorId, String clientIp, String userAgent) {
        String rawRefresh = rawRefreshOpt == null ? '' : rawRefreshOpt.trim()
        if (!rawRefresh.isEmpty()) {
            String hash = jwtService.sha256Hex(rawRefresh)
            RefreshTokenRecord stored = refreshTokenRepository.findByHash(hash)
            if (stored != null) {
                refreshTokenRepository.revokeFamily(stored.familyId)
            }
        }
        if (accessJtiOpt != null && !accessJtiOpt.isEmpty()) {
            valkey.setRaw(CacheKeys.revokedJti(accessJtiOpt), '1', jwtService.accessTokenTtlSeconds)
        }
        auditRepository.record(actorId, 'AUTH_LOGOUT', 'user', actorId, [:], clientIp, userAgent)
    }

    UserWithRoles currentUser(UUID userId) {
        UserWithRoles user = userRepository.findWithRolesById(userId)
        if (user == null) {
            throw new UnauthorizedException('User not found')
        }
        return user
    }

    @CompileStatic
    static class LoginOutcome {
        final Map<String, Object> response
        final String refreshTokenRaw

        LoginOutcome(Map<String, Object> response, String refreshTokenRaw) {
            this.response = response
            this.refreshTokenRaw = refreshTokenRaw
        }
    }
}
