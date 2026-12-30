package services

import auth.{JwtService, PasswordHasher, RateLimiter}
import cache.{CacheKeys, ValkeyCacheService}
import config.{AppConfig, ValidationUtil}
import dtos.AuthTokenResponse
import errors.{BadRequestException, UnauthorizedException}
import models.UserWithRoles
import play.api.libs.json.Json
import repositories.{AuditRepository, RefreshTokenRepository, UserRepository}

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.{Inject, Singleton}

final case class LoginOutcome(response: AuthTokenResponse, refreshTokenRaw: String)

@Singleton
class AuthService @Inject()(
  appConfig: AppConfig,
  userRepo: UserRepository,
  refreshTokenRepo: RefreshTokenRepository,
  auditRepo: AuditRepository,
  passwordHasher: PasswordHasher,
  jwtService: JwtService,
  rateLimiter: RateLimiter,
  valkey: ValkeyCacheService
):

  def login(
    rawEmail: String,
    password: String,
    clientIp: String,
    userAgent: Option[String]
  ): LoginOutcome =
    rateLimiter.checkAuthAttempt(clientIp)
    val email = ValidationUtil.validateEmail(rawEmail)
    if password.isEmpty then
      throw new BadRequestException("Password is required", "VALIDATION_ERROR")

    val user = userRepo.findByEmail(email).getOrElse {
      auditRepo.record(None, "AUTH_LOGIN_FAILED", "user", None, Json.obj("email" -> email, "reason" -> "unknown_user"), Some(clientIp), userAgent)
      throw new UnauthorizedException("Invalid email or password", "INVALID_CREDENTIALS")
    }

    if !user.isActive then
      auditRepo.record(Some(user.id), "AUTH_LOGIN_FAILED", "user", Some(user.id), Json.obj("reason" -> "inactive"), Some(clientIp), userAgent)
      throw new UnauthorizedException("Account is deactivated. Contact an administrator.", "ACCOUNT_DEACTIVATED")

    if !passwordHasher.verify(user.passwordHash, password) then
      auditRepo.record(Some(user.id), "AUTH_LOGIN_FAILED", "user", Some(user.id), Json.obj("reason" -> "bad_password"), Some(clientIp), userAgent)
      throw new UnauthorizedException("Invalid email or password", "INVALID_CREDENTIALS")

    val (roles, perms) = userRepo.getRolesAndPermissions(user.id)
    val (accessToken, _, ttlSec) = jwtService.generateAccessToken(user.id, user.email, user.fullName, roles)

    val rawRefresh  = jwtService.generateOpaqueRefreshToken()
    val refreshHash = jwtService.sha256Hex(rawRefresh)
    val familyId    = UUID.randomUUID()
    val expiresAt   = Instant.now().plus(appConfig.auth.refreshTokenTtlDays.toLong, ChronoUnit.DAYS)

    refreshTokenRepo.create(user.id, familyId, refreshHash, expiresAt, Some(clientIp), userAgent)
    userRepo.recordLastLogin(user.id)
    auditRepo.record(Some(user.id), "AUTH_LOGIN_SUCCESS", "user", Some(user.id), Json.obj("email" -> user.email), Some(clientIp), userAgent)

    val userDto = UserWithRoles(user.id, user.email, user.fullName, user.isActive, roles, perms, Some(Instant.now()), user.createdAt, user.updatedAt)
    LoginOutcome(AuthTokenResponse(accessToken, "Bearer", ttlSec, userDto), rawRefresh)

  def refresh(rawRefreshOpt: Option[String], clientIp: String, userAgent: Option[String]): LoginOutcome =
    val rawRefresh = rawRefreshOpt.map(_.trim).filter(_.nonEmpty).getOrElse(
      throw new UnauthorizedException("Refresh token is missing", "MISSING_REFRESH_TOKEN")
    )
    val hash = jwtService.sha256Hex(rawRefresh)
    val stored = refreshTokenRepo.findByHash(hash).getOrElse(
      throw new UnauthorizedException("Invalid refresh token", "INVALID_REFRESH_TOKEN")
    )

    // Reuse detection: if an already-revoked token is replayed, revoke its entire family
    if stored.revokedAt.isDefined then
      refreshTokenRepo.revokeFamily(stored.familyId)
      auditRepo.record(Some(stored.userId), "AUTH_REFRESH_REUSE_DETECTED", "refresh_token", Some(stored.id), Json.obj("familyId" -> stored.familyId.toString), Some(clientIp), userAgent)
      throw new UnauthorizedException("Refresh token reuse detected. Please log in again.", "TOKEN_REUSE")

    if stored.expiresAt.isBefore(Instant.now()) then
      refreshTokenRepo.revokeFamily(stored.familyId)
      throw new UnauthorizedException("Refresh token has expired", "REFRESH_TOKEN_EXPIRED")

    val user = userRepo.findWithRolesById(stored.userId).getOrElse(
      throw new UnauthorizedException("Account not found", "ACCOUNT_NOT_FOUND")
    )
    if !user.isActive then
      refreshTokenRepo.revokeAllForUser(user.id)
      throw new UnauthorizedException("Account is deactivated", "ACCOUNT_DEACTIVATED")

    val newRawRefresh = jwtService.generateOpaqueRefreshToken()
    val newHash       = jwtService.sha256Hex(newRawRefresh)
    val newExpiresAt  = Instant.now().plus(appConfig.auth.refreshTokenTtlDays.toLong, ChronoUnit.DAYS)

    refreshTokenRepo.rotate(stored.id, user.id, stored.familyId, newHash, newExpiresAt, Some(clientIp), userAgent)
    val (accessToken, _, ttlSec) = jwtService.generateAccessToken(user.id, user.email, user.fullName, user.roles)
    LoginOutcome(AuthTokenResponse(accessToken, "Bearer", ttlSec, user), newRawRefresh)

  def logout(
    rawRefreshOpt: Option[String],
    accessJtiOpt: Option[String],
    actorId: Option[UUID],
    clientIp: String,
    userAgent: Option[String]
  ): Unit =
    rawRefreshOpt.map(_.trim).filter(_.nonEmpty).foreach { raw =>
      val hash = jwtService.sha256Hex(raw)
      refreshTokenRepo.findByHash(hash).foreach { stored =>
        refreshTokenRepo.revokeFamily(stored.familyId)
      }
    }
    accessJtiOpt.filter(_.nonEmpty).foreach { jti =>
      valkey.setRaw(CacheKeys.revokedJti(jti), "1", jwtService.accessTokenTtlSeconds)
    }
    auditRepo.record(actorId, "AUTH_LOGOUT", "user", actorId, Json.obj(), Some(clientIp), userAgent)

  def currentUser(userId: UUID): UserWithRoles =
    userRepo.findWithRolesById(userId).getOrElse(
      throw new UnauthorizedException("User not found")
    )
