package services

import cache.{CacheKeys, ValkeyCacheService}
import config.ValidationUtil
import dtos.{CreateProjectRequest, UpdateProjectRequest}
import errors.{BadRequestException, ForbiddenException, NotFoundException}
import models.*
import play.api.libs.json.Json
import repositories.{AuditRepository, ProjectRepository, UserRepository}

import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class ProjectService @Inject()(
  projectRepo: ProjectRepository,
  userRepo: UserRepository,
  auditRepo: AuditRepository,
  valkey: ValkeyCacheService
):
  import dtos.JsonFormats.given

  private val MembersCacheTtl = 300L
  private val SummaryCacheTtl = 120L

  def ensureCanView(actor: AuthenticatedPrincipal, project: Project): Unit =
    val isPrivileged = actor.isSuperAdmin || actor.isAdmin || project.managerId.contains(actor.userId)
    val isApprovedMember =
      project.approvalStatus == ApprovalStatus.Approved && projectRepo.isMember(project.id, actor.userId)
    if !(isPrivileged || isApprovedMember) then
      throw new ForbiddenException(
        if project.approvalStatus != ApprovalStatus.Approved && projectRepo.isMember(project.id, actor.userId) then
          "This project is waiting for Admin approval before members can access it."
        else
          "You do not have access to this project"
      )

  def ensureCanManage(actor: AuthenticatedPrincipal, project: Project): Unit =
    val allowed =
      actor.isSuperAdmin ||
      actor.isAdmin ||
      project.managerId.contains(actor.userId)
    if !allowed then
      throw new ForbiddenException("You are not authorized to manage this project")

  def listProjects(
    actor: AuthenticatedPrincipal,
    page: Int,
    pageSize: Int,
    search: Option[String],
    statusRaw: Option[String],
    approvalStatusRaw: Option[String] = None
  ): PagedResult[Project] =
    val (p, ps) = ValidationUtil.clampPagination(page, pageSize)
    val statusOpt = statusRaw.map(_.trim).filter(_.nonEmpty).map { s =>
      ProjectStatus.fromString(s).getOrElse(
        throw new BadRequestException(s"Invalid project status: $s", "VALIDATION_ERROR")
      )
    }
    val approvalOpt = approvalStatusRaw.map(_.trim).filter(_.nonEmpty).map { s =>
      ApprovalStatus.fromString(s).getOrElse(
        throw new BadRequestException(s"Invalid approval status: $s", "VALIDATION_ERROR")
      )
    }

    if actor.isSuperAdmin || actor.isAdmin then
      projectRepo.list(p, ps, search, statusOpt, None, None, approvalOpt, onlyApprovedForMember = false)
    else if actor.isProjectManager then
      projectRepo.list(p, ps, search, statusOpt, Some(actor.userId), Some(actor.userId), approvalOpt, onlyApprovedForMember = true)
    else
      projectRepo.list(p, ps, search, statusOpt, None, Some(actor.userId), Some(ApprovalStatus.Approved), onlyApprovedForMember = true)

  def getProject(actor: AuthenticatedPrincipal, id: UUID): Project =
    val cacheKey = CacheKeys.projectSummary(id)
    val project = projectRepo.findById(id).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanView(actor, project)
    valkey.setRaw(cacheKey, Json.stringify(Json.toJson(project)), SummaryCacheTtl)
    project

  def createProject(
    actor: AuthenticatedPrincipal,
    req: CreateProjectRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Project =
    val name = ValidationUtil.requireNonBlank(req.name, "name", 180)
    val desc = req.description.map(_.trim).getOrElse("")
    ValidationUtil.validateDateRange(req.startDate, req.endDate, "startDate", "endDate")

    val status = req.status.map { s =>
      ProjectStatus.fromString(s).getOrElse(
        throw new BadRequestException(s"Invalid project status: $s", "VALIDATION_ERROR")
      )
    }.getOrElse(ProjectStatus.Planning)

    val isAdminOrSuper = actor.isSuperAdmin || actor.isAdmin
    val managerId: Option[UUID] =
      if isAdminOrSuper then
        req.managerId.map { mid =>
          val mgr = userRepo.findWithRolesById(mid).getOrElse(
            throw new BadRequestException("Selected project manager does not exist", "INVALID_MANAGER")
          )
          if !mgr.isActive then
            throw new BadRequestException("Selected project manager is inactive", "INVALID_MANAGER")
          mid
        }
      else
        Some(actor.userId)

    val approvalStatus = if isAdminOrSuper then ApprovalStatus.Approved else ApprovalStatus.PendingApproval
    val approvedBy     = if isAdminOrSuper then Some(actor.userId) else None
    val initialMembers = req.memberIds.getOrElse(Seq.empty).distinct

    val created = projectRepo.create(
      name, desc, req.startDate, req.endDate, managerId, status, actor.userId,
      approvalStatus = approvalStatus,
      approvedBy     = approvedBy,
      initialMemberIds = initialMembers
    )
    valkey.invalidateProject(created.id, created.managerId, initialMembers)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_CREATED",
      "project",
      Some(created.id),
      Json.obj(
        "name"           -> created.name,
        "managerId"      -> created.managerId.map(_.toString),
        "approvalStatus" -> created.approvalStatus.value,
        "initialMembers" -> initialMembers.size
      ),
      clientIp,
      userAgent
    )
    created

  def approveProject(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Project =
    val existing = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    val updated  = projectRepo.approve(projectId, actor.userId)
    val members  = projectRepo.listMembers(projectId).map(_.userId)
    valkey.invalidateProject(projectId, updated.managerId, members)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_APPROVED",
      "project",
      Some(projectId),
      Json.obj("name" -> existing.name, "previousApprovalStatus" -> existing.approvalStatus.value),
      clientIp,
      userAgent
    )
    updated

  def rejectProject(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    reasonOpt: Option[String],
    clientIp: Option[String],
    userAgent: Option[String]
  ): Project =
    val existing = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    val cleanReason = reasonOpt.map(_.trim).filter(_.nonEmpty).map(_.take(500))
    val updated  = projectRepo.reject(projectId, actor.userId, cleanReason)
    val members  = projectRepo.listMembers(projectId).map(_.userId)
    valkey.invalidateProject(projectId, updated.managerId, members)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_REJECTED",
      "project",
      Some(projectId),
      Json.obj("name" -> existing.name, "reason" -> cleanReason.getOrElse("")),
      clientIp,
      userAgent
    )
    updated

  def updateProject(
    actor: AuthenticatedPrincipal,
    id: UUID,
    req: UpdateProjectRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Project =
    val existing = projectRepo.findById(id).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanManage(actor, existing)

    val name = ValidationUtil.requireNonBlank(req.name, "name", 180)
    val desc = req.description.map(_.trim).getOrElse("")
    ValidationUtil.validateDateRange(req.startDate, req.endDate, "startDate", "endDate")

    val status = req.status.map { s =>
      ProjectStatus.fromString(s).getOrElse(
        throw new BadRequestException(s"Invalid project status: $s", "VALIDATION_ERROR")
      )
    }.getOrElse(existing.status)

    val updated = projectRepo.update(id, name, desc, req.startDate, req.endDate, status)
    val memberIds = projectRepo.listMembers(id).map(_.userId)
    valkey.invalidateProject(id, updated.managerId, memberIds)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_UPDATED",
      "project",
      Some(id),
      Json.obj("name" -> updated.name, "status" -> updated.status.value),
      clientIp,
      userAgent
    )
    updated

  def assignManager(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    managerId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Project =
    val existing = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    val mgr = userRepo.findWithRolesById(managerId).getOrElse(
      throw new NotFoundException("Manager user not found")
    )
    if !mgr.isActive then
      throw new BadRequestException("Cannot assign an inactive user as project manager", "INVALID_MANAGER")
    if !(mgr.roles.contains(RoleCodes.ProjectManager) || mgr.roles.contains(RoleCodes.Admin) || mgr.roles.contains(RoleCodes.SuperAdmin)) then
      throw new BadRequestException("User must hold PROJECT_MANAGER role (or higher)", "INVALID_MANAGER")

    val updated = projectRepo.assignManager(projectId, managerId)
    existing.managerId.foreach(oldMgr => valkey.delete(CacheKeys.dashboardManager(oldMgr)))
    valkey.invalidateProject(projectId, Some(managerId))
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_MANAGER_ASSIGNED",
      "project",
      Some(projectId),
      Json.obj("previousManagerId" -> existing.managerId.map(_.toString), "managerId" -> managerId.toString),
      clientIp,
      userAgent
    )
    updated

  def listMembers(actor: AuthenticatedPrincipal, projectId: UUID): Seq[ProjectMember] =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanView(actor, project)
    projectRepo.listMembers(projectId)

  def addMember(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    userId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Seq[ProjectMember] =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanManage(actor, project)

    val user = userRepo.findWithRolesById(userId).getOrElse(throw new NotFoundException("User not found"))
    if !user.isActive then
      throw new BadRequestException("Cannot add an inactive user to a project", "USER_INACTIVE")

    projectRepo.addMember(projectId, userId, actor.userId)
    valkey.invalidateProject(projectId, project.managerId, Seq(userId))
    val members = projectRepo.listMembers(projectId)
    valkey.setRaw(CacheKeys.projectMembers(projectId), Json.stringify(Json.toJson(members)), MembersCacheTtl)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_MEMBER_ADDED",
      "project",
      Some(projectId),
      Json.obj("userId" -> userId.toString, "email" -> user.email),
      clientIp,
      userAgent
    )
    members

  def removeMember(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    userId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Unit =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanManage(actor, project)

    projectRepo.removeMember(projectId, userId)
    valkey.invalidateProject(projectId, project.managerId, Seq(userId))
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_MEMBER_REMOVED",
      "project",
      Some(projectId),
      Json.obj("userId" -> userId.toString),
      clientIp,
      userAgent
    )

  def getProgress(actor: AuthenticatedPrincipal, projectId: UUID): play.api.libs.json.JsObject =
    val p = getProject(actor, projectId)
    val total = p.todoCount + p.doingCount + p.doneCount
    val pct = if total == 0 then 0 else Math.round((p.doneCount.toDouble / total.toDouble) * 100.0).toInt
    Json.obj(
      "projectId"       -> p.id,
      "projectName"     -> p.name,
      "status"          -> p.status.value,
      "memberCount"     -> p.memberCount,
      "todoCount"       -> p.todoCount,
      "doingCount"      -> p.doingCount,
      "doneCount"       -> p.doneCount,
      "totalTasks"      -> total,
      "progressPercent" -> pct
    )

  def getMemberStats(actor: AuthenticatedPrincipal, projectId: UUID): play.api.libs.json.JsObject =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanManage(actor, project)
    val (stats, unassigned) = projectRepo.getMemberStats(projectId)
    Json.obj(
      "projectId"       -> project.id,
      "projectName"     -> project.name,
      "unassignedTasks" -> unassigned,
      "members"         -> Json.toJson(stats)
    )

  def deleteProject(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    clientIp: Option[String],
    userAgent: Option[String]
  ): Unit =
    val existing = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    ensureCanManage(actor, existing)

    val memberIds = projectRepo.listMembers(projectId).map(_.userId)
    val (deletedTasks, deletedMembers) = projectRepo.deleteProject(projectId)
    valkey.invalidateProject(projectId, existing.managerId, memberIds)
    auditRepo.record(
      Some(actor.userId),
      "PROJECT_DELETED",
      "project",
      Some(projectId),
      Json.obj(
        "name"           -> existing.name,
        "deletedTasks"   -> deletedTasks,
        "deletedMembers" -> deletedMembers
      ),
      clientIp,
      userAgent
    )
