package services

import cache.ValkeyCacheService
import config.ValidationUtil
import dtos.{CreateRoleRequest, UpdateRoleRequest}
import errors.{BadRequestException, ConflictException, NotFoundException}
import models.{AuthenticatedPrincipal, Permission, Role, RoleCodes}
import play.api.libs.json.Json
import repositories.{AuditRepository, RoleRepository}

import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class RoleService @Inject()(
  roleRepo: RoleRepository,
  auditRepo: AuditRepository,
  valkey: ValkeyCacheService
):
  def listRoles(): Seq[Role] = roleRepo.listRoles()
  def listPermissions(): Seq[Permission] = roleRepo.listPermissions()

  def createRole(
    actor: AuthenticatedPrincipal,
    req: CreateRoleRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Role =
    val code = ValidationUtil.requireNonBlank(req.code, "code", 64).toUpperCase.replaceAll("[^A-Z0-9_]", "_")
    val name = ValidationUtil.requireNonBlank(req.name, "name", 120)
    val perms = validatePermissionCodes(req.permissionCodes)

    if roleRepo.findExistingRoleCodes(Seq(code)).nonEmpty then
      throw new ConflictException(s"Role code $code already exists", "ROLE_EXISTS")

    val created = roleRepo.createRole(code, name, req.description.map(_.trim).filter(_.nonEmpty), perms)
    auditRepo.record(
      Some(actor.userId),
      "ROLE_CREATED",
      "role",
      Some(created.id),
      Json.obj("code" -> created.code, "permissions" -> created.permissions),
      clientIp,
      userAgent
    )
    created

  def updateRole(
    actor: AuthenticatedPrincipal,
    id: UUID,
    req: UpdateRoleRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Role =
    val existing = roleRepo.findRoleById(id).getOrElse(
      throw new NotFoundException("Role not found")
    )
    val name  = ValidationUtil.requireNonBlank(req.name, "name", 120)
    val perms = validatePermissionCodes(req.permissionCodes)

    if existing.code == RoleCodes.SuperAdmin then
      val allPerms = roleRepo.listPermissions().map(_.code).toSet
      if perms.toSet != allPerms then
        throw new BadRequestException("SUPER_ADMIN role must retain all system permissions", "SUPER_ADMIN_IMMUTABLE")

    val (updated, affectedUsers) = roleRepo.updateRole(id, name, req.description.map(_.trim).filter(_.nonEmpty), perms)
    affectedUsers.foreach(valkey.invalidateUserAuth)
    auditRepo.record(
      Some(actor.userId),
      "ROLE_UPDATED",
      "role",
      Some(id),
      Json.obj("code" -> updated.code, "permissions" -> updated.permissions),
      clientIp,
      userAgent
    )
    updated

  private def validatePermissionCodes(raw: Seq[String]): Seq[String] =
    val codes = raw.map(_.trim).filter(_.nonEmpty).distinct
    if codes.nonEmpty then
      val valid   = roleRepo.findExistingPermissionCodes(codes)
      val invalid = codes.filterNot(valid.contains)
      if invalid.nonEmpty then
        throw new BadRequestException(s"Unknown permissions: ${invalid.mkString(", ")}", "INVALID_PERMISSION")
    codes
