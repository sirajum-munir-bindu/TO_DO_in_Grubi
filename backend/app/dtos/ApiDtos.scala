package dtos

import models.*
import play.api.libs.json.*

import java.time.{Instant, LocalDate}
import java.util.UUID

object ApiEnvelope:
  def ok[A: Writes](data: A): JsObject =
    Json.obj("data" -> Json.toJson(data))

  def paged[A: Writes](result: PagedResult[A]): JsObject =
    Json.obj(
      "data" -> Json.toJson(result.items),
      "meta" -> Json.obj(
        "page"       -> result.page,
        "pageSize"   -> result.pageSize,
        "total"      -> result.total,
        "totalPages" -> Math.max(1L, Math.ceil(result.total.toDouble / result.pageSize.toDouble).toLong)
      )
    )

object JsonFormats:
  given Format[ProjectStatus] = Format(
    Reads {
      case JsString(s) => ProjectStatus.fromString(s).map(JsSuccess(_)).getOrElse(JsError(s"Invalid project status: $s"))
      case _           => JsError("Expected string for project status")
    },
    Writes(s => JsString(s.value))
  )

  given Format[TaskPriority] = Format(
    Reads {
      case JsString(s) => TaskPriority.fromString(s).map(JsSuccess(_)).getOrElse(JsError(s"Invalid task priority: $s"))
      case _           => JsError("Expected string for task priority")
    },
    Writes(p => JsString(p.value))
  )

  given Format[TaskStatus] = Format(
    Reads {
      case JsString(s) => TaskStatus.fromString(s).map(JsSuccess(_)).getOrElse(JsError(s"Invalid task status: $s"))
      case _           => JsError("Expected string for task status")
    },
    Writes(s => JsString(s.value))
  )

  given Writes[UserWithRoles] = (u: UserWithRoles) => Json.obj(
    "id"          -> u.id,
    "email"       -> u.email,
    "fullName"    -> u.fullName,
    "isActive"    -> u.isActive,
    "roles"       -> u.roles,
    "permissions" -> u.permissions.toSeq.sorted,
    "lastLoginAt" -> u.lastLoginAt,
    "createdAt"   -> u.createdAt,
    "updatedAt"   -> u.updatedAt
  )

  given Writes[Role] = (r: Role) => Json.obj(
    "id"          -> r.id,
    "code"        -> r.code,
    "name"        -> r.name,
    "description" -> r.description,
    "isSystem"    -> r.isSystem,
    "permissions" -> r.permissions,
    "createdAt"   -> r.createdAt,
    "updatedAt"   -> r.updatedAt
  )

  given Writes[Permission] = (p: Permission) => Json.obj(
    "id"          -> p.id,
    "code"        -> p.code,
    "resource"    -> p.resource,
    "action"      -> p.action,
    "description" -> p.description
  )

  given Writes[Project] = (p: Project) =>
    val total = p.todoCount + p.doingCount + p.doneCount
    val pct   = if total == 0 then 0 else Math.round((p.doneCount.toDouble / total.toDouble) * 100.0).toInt
    Json.obj(
      "id"              -> p.id,
      "name"            -> p.name,
      "description"     -> p.description,
      "startDate"       -> p.startDate,
      "endDate"         -> p.endDate,
      "managerId"       -> p.managerId,
      "managerName"     -> p.managerName,
      "status"          -> p.status.value,
      "approvalStatus"  -> p.approvalStatus.value,
      "approvedBy"      -> p.approvedBy,
      "approvedByName"  -> p.approvedByName,
      "approvedAt"      -> p.approvedAt,
      "rejectionReason" -> p.rejectionReason,
      "createdBy"       -> p.createdBy,
      "memberCount"     -> p.memberCount,
      "taskCounts"      -> Json.obj(
        "todo"  -> p.todoCount,
        "doing" -> p.doingCount,
        "done"  -> p.doneCount,
        "total" -> total
      ),
      "progressPercent" -> pct,
      "createdAt"       -> p.createdAt,
      "updatedAt"       -> p.updatedAt,
      "archivedAt"      -> p.archivedAt
    )

  given Writes[ProjectMember] = (m: ProjectMember) => Json.obj(
    "projectId" -> m.projectId,
    "userId"    -> m.userId,
    "email"     -> m.email,
    "fullName"  -> m.fullName,
    "roles"     -> m.roles,
    "isActive"  -> m.isActive,
    "addedBy"   -> m.addedBy,
    "joinedAt"  -> m.joinedAt
  )

  given Writes[ProjectMemberStat] = (s: ProjectMemberStat) => Json.obj(
    "userId"            -> s.userId,
    "fullName"          -> s.fullName,
    "email"             -> s.email,
    "roles"             -> s.roles,
    "isActive"          -> s.isActive,
    "todoCount"         -> s.todoCount,
    "doingCount"        -> s.doingCount,
    "doneCount"         -> s.doneCount,
    "pendingCount"      -> s.pendingCount,
    "overdueCount"      -> s.overdueCount,
    "totalTasks"        -> s.totalTasks,
    "completionPercent" -> s.completionPercent
  )

  given Writes[TaskRecord] = (t: TaskRecord) => Json.obj(
    "id"            -> t.id,
    "projectId"     -> t.projectId,
    "projectName"   -> t.projectName,
    "title"         -> t.title,
    "description"   -> t.description,
    "assigneeId"    -> t.assigneeId,
    "assigneeName"  -> t.assigneeName,
    "assigneeEmail" -> t.assigneeEmail,
    "createdBy"     -> t.createdBy,
    "createdByName" -> t.createdByName,
    "priority"      -> t.priority.value,
    "status"        -> t.status.value,
    "startDate"     -> t.startDate,
    "dueDate"       -> t.dueDate,
    "completedAt"   -> t.completedAt,
    "version"       -> t.version,
    "createdAt"     -> t.createdAt,
    "updatedAt"     -> t.updatedAt
  )

  given Writes[TaskHistoryEntry] = (h: TaskHistoryEntry) => Json.obj(
    "id"            -> h.id,
    "taskId"        -> h.taskId,
    "projectId"     -> h.projectId,
    "changedBy"     -> h.changedBy,
    "changedByName" -> h.changedByName,
    "fromStatus"    -> h.fromStatus,
    "toStatus"      -> h.toStatus,
    "note"          -> h.note,
    "changedAt"     -> h.changedAt
  )

  given Writes[AuditLogEntry] = (a: AuditLogEntry) => Json.obj(
    "id"         -> a.id,
    "actorId"    -> a.actorId,
    "actorEmail" -> a.actorEmail,
    "action"     -> a.action,
    "entityType" -> a.entityType,
    "entityId"   -> a.entityId,
    "metadata"   -> scala.util.Try(Json.parse(a.metadataJson)).getOrElse(Json.obj()),
    "ipAddress"  -> a.ipAddress,
    "userAgent"  -> a.userAgent,
    "createdAt"  -> a.createdAt
  )

  given Writes[SystemSetting] = (s: SystemSetting) => Json.obj(
    "key"         -> s.key,
    "value"       -> s.value,
    "description" -> s.description,
    "updatedBy"   -> s.updatedBy,
    "updatedAt"   -> s.updatedAt
  )

// --- Request DTOs ---

final case class LoginRequest(email: String, password: String)
object LoginRequest:
  given Reads[LoginRequest] = Json.reads[LoginRequest]

final case class CreateUserRequest(
  email: String,
  fullName: String,
  password: String,
  roles: Seq[String]
)
object CreateUserRequest:
  given Reads[CreateUserRequest] = Json.reads[CreateUserRequest]

final case class UpdateUserRequest(
  fullName: String,
  isActive: Option[Boolean] = None
)
object UpdateUserRequest:
  given Reads[UpdateUserRequest] = Json.reads[UpdateUserRequest]

final case class UpdateUserRolesRequest(roles: Seq[String])
object UpdateUserRolesRequest:
  given Reads[UpdateUserRolesRequest] = Json.reads[UpdateUserRolesRequest]

final case class CreateRoleRequest(
  code: String,
  name: String,
  description: Option[String] = None,
  permissionCodes: Seq[String] = Seq.empty
)
object CreateRoleRequest:
  given Reads[CreateRoleRequest] = Json.reads[CreateRoleRequest]

final case class UpdateRoleRequest(
  name: String,
  description: Option[String] = None,
  permissionCodes: Seq[String]
)
object UpdateRoleRequest:
  given Reads[UpdateRoleRequest] = Json.reads[UpdateRoleRequest]

final case class CreateProjectRequest(
  name: String,
  description: Option[String] = None,
  startDate: Option[LocalDate] = None,
  endDate: Option[LocalDate] = None,
  managerId: Option[UUID] = None,
  status: Option[String] = None,
  memberIds: Option[Seq[UUID]] = None
)
object CreateProjectRequest:
  given Reads[CreateProjectRequest] = Json.reads[CreateProjectRequest]

final case class RejectProjectRequest(
  reason: Option[String] = None
)
object RejectProjectRequest:
  given Reads[RejectProjectRequest] = Json.reads[RejectProjectRequest]

final case class UpdateProjectRequest(
  name: String,
  description: Option[String] = None,
  startDate: Option[LocalDate] = None,
  endDate: Option[LocalDate] = None,
  status: Option[String] = None
)
object UpdateProjectRequest:
  given Reads[UpdateProjectRequest] = Json.reads[UpdateProjectRequest]

final case class AssignManagerRequest(managerId: UUID)
object AssignManagerRequest:
  given Reads[AssignManagerRequest] = Json.reads[AssignManagerRequest]

final case class AddProjectMemberRequest(userId: UUID)
object AddProjectMemberRequest:
  given Reads[AddProjectMemberRequest] = Json.reads[AddProjectMemberRequest]

final case class CreateTaskRequest(
  title: String,
  description: Option[String] = None,
  assigneeId: Option[UUID] = None,
  priority: Option[String] = None,
  startDate: Option[LocalDate] = None,
  dueDate: Option[LocalDate] = None
)
object CreateTaskRequest:
  given Reads[CreateTaskRequest] = Json.reads[CreateTaskRequest]

final case class UpdateTaskRequest(
  title: String,
  description: Option[String] = None,
  assigneeId: Option[UUID] = None,
  priority: Option[String] = None,
  startDate: Option[LocalDate] = None,
  dueDate: Option[LocalDate] = None
)
object UpdateTaskRequest:
  given Reads[UpdateTaskRequest] = Json.reads[UpdateTaskRequest]

final case class UpdateTaskStatusRequest(
  status: String,
  version: Option[Int] = None,
  note: Option[String] = None
)
object UpdateTaskStatusRequest:
  given Reads[UpdateTaskStatusRequest] = Json.reads[UpdateTaskStatusRequest]

final case class UpdateSystemSettingRequest(
  key: String,
  value: String
)
object UpdateSystemSettingRequest:
  given Reads[UpdateSystemSettingRequest] = Json.reads[UpdateSystemSettingRequest]

final case class AuthTokenResponse(
  accessToken: String,
  tokenType: String,
  expiresInSeconds: Long,
  user: UserWithRoles
)
object AuthTokenResponse:
  import JsonFormats.given
  given Writes[AuthTokenResponse] = (r: AuthTokenResponse) => Json.obj(
    "accessToken"      -> r.accessToken,
    "tokenType"        -> r.tokenType,
    "expiresInSeconds" -> r.expiresInSeconds,
    "user"             -> r.user
  )
