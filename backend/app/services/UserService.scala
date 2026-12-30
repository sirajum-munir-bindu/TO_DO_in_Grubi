package services

import auth.PasswordHasher
import cache.ValkeyCacheService
import config.ValidationUtil
import dtos.{CreateUserRequest, UpdateUserRequest, UpdateUserRolesRequest}
import errors.{BadRequestException, ConflictException, ForbiddenException, NotFoundException}
import models.{AuthenticatedPrincipal, PagedResult, RoleCodes, UserWithRoles}
import play.api.libs.json.Json
import repositories.{AuditRepository, RefreshTokenRepository, RoleRepository, UserRepository}

import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class UserService @Inject()(
  userRepo: UserRepository,
  roleRepo: RoleRepository,
  refreshTokenRepo: RefreshTokenRepository,
  auditRepo: AuditRepository,
  passwordHasher: PasswordHasher,
  valkey: ValkeyCacheService
):

  def listUsers(
    actor: AuthenticatedPrincipal,
    page: Int,
    pageSize: Int,
    search: Option[String],
    roleFilter: Option[String],
    isActive: Option[Boolean]
  ): PagedResult[UserWithRoles] =
    val (p, ps) = ValidationUtil.clampPagination(page, pageSize)
    val excludeSuperAdmin = if actor.isSuperAdmin then None else Some(RoleCodes.SuperAdmin)
    userRepo.list(p, ps, search, roleFilter, isActive, excludeSuperAdmin)

  def listAssignableMembers(): Seq[play.api.libs.json.JsObject] =
    userRepo.listAssignableEmployees().map { case (id, name, email, roles) =>
      Json.obj("id" -> id, "fullName" -> name, "email" -> email, "roles" -> roles)
    }

  def getUser(actor: AuthenticatedPrincipal, id: UUID): UserWithRoles =
    val user = userRepo.findWithRolesById(id).getOrElse(
      throw new NotFoundException("User not found")
    )
    if !actor.isSuperAdmin && user.roles.contains(RoleCodes.SuperAdmin) then
      throw new ForbiddenException("Cannot view Super Admin account")
    user

  def createUser(
    actor: AuthenticatedPrincipal,
    req: CreateUserRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): UserWithRoles =
    val email    = ValidationUtil.validateEmail(req.email)
    val fullName = ValidationUtil.requireNonBlank(req.fullName, "fullName", 150)
    ValidationUtil.validatePassword(req.password)

    val roles = req.roles.map(_.trim.toUpperCase).filter(_.nonEmpty).distinct
    if roles.isEmpty then
      throw new BadRequestException("At least one role must be assigned", "VALIDATION_ERROR")

    val existing = roleRepo.findExistingRoleCodes(roles)
    val missing  = roles.filterNot(existing.contains)
    if missing.nonEmpty then
      throw new BadRequestException(s"Unknown roles: ${missing.mkString(", ")}", "INVALID_ROLE")

    enforceRoleGrantAuthority(actor, roles)

    if userRepo.findByEmail(email).isDefined then
      throw new ConflictException(s"An account with email $email already exists", "EMAIL_ALREADY_EXISTS")

    val hash    = passwordHasher.hash(req.password)
    val created = userRepo.createUser(email, fullName, hash, roles, Some(actor.userId))
    valkey.invalidateGlobalDashboards()
    auditRepo.record(
      Some(actor.userId),
      "USER_CREATED",
      "user",
      Some(created.id),
      Json.obj("email" -> created.email, "roles" -> created.roles),
      clientIp,
      userAgent
    )
    created

  def updateUser(
    actor: AuthenticatedPrincipal,
    targetId: UUID,
    req: UpdateUserRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): UserWithRoles =
    val target = userRepo.findWithRolesById(targetId).getOrElse(
      throw new NotFoundException("User not found")
    )
    enforceTargetManageAuthority(actor, target)

    val fullName = ValidationUtil.requireNonBlank(req.fullName, "fullName", 150)
    val updated  = userRepo.updateUser(targetId, fullName, req.isActive)

    if req.isActive.contains(false) then
      refreshTokenRepo.revokeAllForUser(targetId)
    valkey.invalidateUserAuth(targetId)
    auditRepo.record(
      Some(actor.userId),
      "USER_UPDATED",
      "user",
      Some(targetId),
      Json.obj("fullName" -> fullName, "isActive" -> updated.isActive),
      clientIp,
      userAgent
    )
    updated

  def updateRoles(
    actor: AuthenticatedPrincipal,
    targetId: UUID,
    req: UpdateUserRolesRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): UserWithRoles =
    val target = userRepo.findWithRolesById(targetId).getOrElse(
      throw new NotFoundException("User not found")
    )
    enforceTargetManageAuthority(actor, target)

    val roles = req.roles.map(_.trim.toUpperCase).filter(_.nonEmpty).distinct
    if roles.isEmpty then
      throw new BadRequestException("At least one role must be assigned", "VALIDATION_ERROR")

    val existing = roleRepo.findExistingRoleCodes(roles)
    val missing  = roles.filterNot(existing.contains)
    if missing.nonEmpty then
      throw new BadRequestException(s"Unknown roles: ${missing.mkString(", ")}", "INVALID_ROLE")

    enforceRoleGrantAuthority(actor, roles)

    val updated = userRepo.replaceRoles(targetId, roles, actor.userId)
    valkey.invalidateUserAuth(targetId)
    auditRepo.record(
      Some(actor.userId),
      "USER_ROLES_UPDATED",
      "user",
      Some(targetId),
      Json.obj("previousRoles" -> target.roles, "newRoles" -> updated.roles),
      clientIp,
      userAgent
    )
    updated

  def deactivateUser(
    actor: AuthenticatedPrincipal,
    targetId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Unit =
    if actor.userId == targetId then
      throw new BadRequestException("You cannot deactivate your own account", "SELF_DEACTIVATION_FORBIDDEN")

    val target = userRepo.findWithRolesById(targetId).getOrElse(
      throw new NotFoundException("User not found")
    )
    enforceTargetManageAuthority(actor, target)

    userRepo.deactivate(targetId)
    refreshTokenRepo.revokeAllForUser(targetId)
    valkey.invalidateUserAuth(targetId)
    auditRepo.record(
      Some(actor.userId),
      "USER_DEACTIVATED",
      "user",
      Some(targetId),
      Json.obj("email" -> target.email),
      clientIp,
      userAgent
    )

  def deleteUserPermanently(
    actor: AuthenticatedPrincipal,
    targetId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Unit =
    if !actor.isSuperAdmin then
      throw new ForbiddenException("Only Super Admin can permanently delete user accounts")
    if actor.userId == targetId then
      throw new BadRequestException("You cannot delete your own account", "SELF_DELETE_FORBIDDEN")

    val target = userRepo.findWithRolesById(targetId).getOrElse(
      throw new NotFoundException("User not found")
    )
    if target.roles.contains(RoleCodes.SuperAdmin) then
      throw new ForbiddenException("Cannot permanently delete a Super Admin account. Change its role or deactivate it first.")

    userRepo.permanentDelete(targetId, target.email) match
      case Left(reason) =>
        throw new ConflictException(reason, "USER_HAS_RECORDS")
      case Right(_) =>
        valkey.invalidateUserAuth(targetId)
        auditRepo.record(
          Some(actor.userId),
          "USER_DELETED",
          "user",
          Some(targetId),
          Json.obj("email" -> target.email, "fullName" -> target.fullName),
          clientIp,
          userAgent
        )

  private def enforceRoleGrantAuthority(actor: AuthenticatedPrincipal, roles: Seq[String]): Unit =
    if !actor.isSuperAdmin then
      val privileged = roles.filter(r => r == RoleCodes.SuperAdmin || r == RoleCodes.Admin)
      if privileged.nonEmpty then
        throw new ForbiddenException("Only Super Admin can assign Super Admin or Admin roles")
      val disallowed = roles.filterNot(r => r == RoleCodes.ProjectManager || r == RoleCodes.Employee)
      if disallowed.nonEmpty then
        throw new ForbiddenException(s"Only Super Admin can assign roles: ${disallowed.mkString(", ")}")

  private def enforceTargetManageAuthority(actor: AuthenticatedPrincipal, target: UserWithRoles): Unit =
    if !actor.isSuperAdmin &&
      (target.roles.contains(RoleCodes.SuperAdmin) || target.roles.contains(RoleCodes.Admin))
    then
      throw new ForbiddenException("Only Super Admin can modify Admin or Super Admin accounts")
