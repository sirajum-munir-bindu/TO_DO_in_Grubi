package models

import java.time.{Instant, LocalDate}
import java.util.UUID

object RoleCodes:
  val SuperAdmin     = "SUPER_ADMIN"
  val Admin          = "ADMIN"
  val ProjectManager = "PROJECT_MANAGER"
  val Employee       = "EMPLOYEE"
  val AllSystem: Set[String] = Set(SuperAdmin, Admin, ProjectManager, Employee)

object Permissions:
  val UsersReadAll          = "users:read_all"
  val UsersCreateAdmin      = "users:create_admin"
  val UsersCreateManager    = "users:create_manager"
  val UsersCreateEmployee   = "users:create_employee"
  val UsersUpdate           = "users:update"
  val UsersDeactivate       = "users:deactivate"
  val RolesRead             = "roles:read"
  val RolesManage           = "roles:manage"
  val SystemSettings        = "system:settings"
  val AuditRead             = "audit:read"
  val ProjectsReadAll       = "projects:read_all"
  val ProjectsReadAssigned  = "projects:read_assigned"
  val ProjectsCreate        = "projects:create"
  val ProjectsUpdate        = "projects:update"
  val ProjectsAssignManager = "projects:assign_manager"
  val ProjectsManageMembers = "projects:manage_members"
  val ProjectsApprove       = "projects:approve"
  val TasksRead             = "tasks:read"
  val TasksCreate           = "tasks:create"
  val TasksUpdate           = "tasks:update"
  val TasksUpdateStatus     = "tasks:update_status"
  val DashboardSuperAdmin   = "dashboard:super_admin"
  val DashboardAdmin        = "dashboard:admin"
  val DashboardManager      = "dashboard:manager"
  val DashboardEmployee     = "dashboard:employee"

enum ProjectStatus(val value: String):
  case Planning  extends ProjectStatus("PLANNING")
  case Active    extends ProjectStatus("ACTIVE")
  case OnHold    extends ProjectStatus("ON_HOLD")
  case Completed extends ProjectStatus("COMPLETED")
  case Archived  extends ProjectStatus("ARCHIVED")

object ProjectStatus:
  def fromString(raw: String): Option[ProjectStatus] =
    val norm = raw.trim.toUpperCase.replace('-', '_').replace(' ', '_')
    values.find(_.value == norm)

enum ApprovalStatus(val value: String):
  case PendingApproval extends ApprovalStatus("PENDING_APPROVAL")
  case Approved        extends ApprovalStatus("APPROVED")
  case Rejected        extends ApprovalStatus("REJECTED")

object ApprovalStatus:
  def fromString(raw: String): Option[ApprovalStatus] =
    val norm = raw.trim.toUpperCase.replace('-', '_').replace(' ', '_')
    values.find(_.value == norm)

enum TaskPriority(val value: String):
  case Low    extends TaskPriority("LOW")
  case Medium extends TaskPriority("MEDIUM")
  case High   extends TaskPriority("HIGH")
  case Urgent extends TaskPriority("URGENT")

object TaskPriority:
  def fromString(raw: String): Option[TaskPriority] =
    val norm = raw.trim.toUpperCase
    values.find(_.value == norm)

enum TaskStatus(val value: String):
  case Todo  extends TaskStatus("TODO")
  case Doing extends TaskStatus("DOING")
  case Done  extends TaskStatus("DONE")

object TaskStatus:
  def fromString(raw: String): Option[TaskStatus] =
    val norm = raw.trim.toUpperCase.replace(' ', '_')
    values.find(_.value == norm)

  /**
   * Allowed workflow transitions:
   * - TODO  -> DOING (any eligible assignee, PM, or Super Admin; subject to 1-DOING rule)
   * - DOING -> TODO  (pause/unblock project; assignee, PM, or Super Admin)
   * - DOING -> DONE  (complete task; assignee, PM, or Super Admin)
   * - DONE  -> TODO  (reopen; PM or Super Admin only)
   */
  def isAllowedTransition(from: TaskStatus, to: TaskStatus, isManagerOrSuperAdmin: Boolean): Boolean =
    (from, to) match
      case (TaskStatus.Todo, TaskStatus.Doing)  => true
      case (TaskStatus.Doing, TaskStatus.Todo)  => true
      case (TaskStatus.Doing, TaskStatus.Done)  => true
      case (TaskStatus.Done, TaskStatus.Todo)   => isManagerOrSuperAdmin
      case (f, t) if f == t                     => true
      case _                                    => false

final case class User(
  id: UUID,
  email: String,
  fullName: String,
  passwordHash: String,
  isActive: Boolean,
  lastLoginAt: Option[Instant],
  createdAt: Instant,
  updatedAt: Instant,
  deletedAt: Option[Instant]
)

final case class UserWithRoles(
  id: UUID,
  email: String,
  fullName: String,
  isActive: Boolean,
  roles: Seq[String],
  permissions: Set[String],
  lastLoginAt: Option[Instant],
  createdAt: Instant,
  updatedAt: Instant
)

final case class Role(
  id: UUID,
  code: String,
  name: String,
  description: Option[String],
  isSystem: Boolean,
  permissions: Seq[String],
  createdAt: Instant,
  updatedAt: Instant
)

final case class Permission(
  id: UUID,
  code: String,
  resource: String,
  action: String,
  description: Option[String]
)

final case class Project(
  id: UUID,
  name: String,
  description: String,
  startDate: Option[LocalDate],
  endDate: Option[LocalDate],
  managerId: Option[UUID],
  managerName: Option[String],
  status: ProjectStatus,
  approvalStatus: ApprovalStatus,
  approvedBy: Option[UUID],
  approvedByName: Option[String],
  approvedAt: Option[Instant],
  rejectionReason: Option[String],
  createdBy: UUID,
  memberCount: Int,
  todoCount: Int,
  doingCount: Int,
  doneCount: Int,
  createdAt: Instant,
  updatedAt: Instant,
  archivedAt: Option[Instant]
)

final case class ProjectMember(
  projectId: UUID,
  userId: UUID,
  email: String,
  fullName: String,
  roles: Seq[String],
  isActive: Boolean,
  addedBy: UUID,
  joinedAt: Instant
)

final case class ProjectMemberStat(
  userId: UUID,
  fullName: String,
  email: String,
  roles: Seq[String],
  isActive: Boolean,
  todoCount: Int,
  doingCount: Int,
  doneCount: Int,
  pendingCount: Int,
  overdueCount: Int,
  totalTasks: Int,
  completionPercent: Int
)

final case class TaskRecord(
  id: UUID,
  projectId: UUID,
  projectName: String,
  title: String,
  description: String,
  assigneeId: Option[UUID],
  assigneeName: Option[String],
  assigneeEmail: Option[String],
  createdBy: UUID,
  createdByName: Option[String],
  priority: TaskPriority,
  status: TaskStatus,
  startDate: Option[LocalDate],
  dueDate: Option[LocalDate],
  completedAt: Option[Instant],
  version: Int,
  createdAt: Instant,
  updatedAt: Instant
)

final case class TaskHistoryEntry(
  id: UUID,
  taskId: UUID,
  projectId: UUID,
  changedBy: UUID,
  changedByName: Option[String],
  fromStatus: Option[String],
  toStatus: String,
  note: Option[String],
  changedAt: Instant
)

final case class AuditLogEntry(
  id: UUID,
  actorId: Option[UUID],
  actorEmail: Option[String],
  action: String,
  entityType: String,
  entityId: Option[UUID],
  metadataJson: String,
  ipAddress: Option[String],
  userAgent: Option[String],
  createdAt: Instant
)

final case class SystemSetting(
  key: String,
  value: String,
  description: Option[String],
  updatedBy: Option[UUID],
  updatedAt: Instant
)

final case class RefreshTokenRecord(
  id: UUID,
  userId: UUID,
  familyId: UUID,
  tokenHash: String,
  expiresAt: Instant,
  revokedAt: Option[Instant],
  replacedBy: Option[UUID]
)

final case class AuthenticatedPrincipal(
  userId: UUID,
  email: String,
  fullName: String,
  roles: Set[String],
  permissions: Set[String],
  tokenJti: String
):
  def isSuperAdmin: Boolean     = roles.contains(RoleCodes.SuperAdmin)
  def isAdmin: Boolean          = roles.contains(RoleCodes.Admin)
  def isProjectManager: Boolean = roles.contains(RoleCodes.ProjectManager)
  def isEmployee: Boolean       = roles.contains(RoleCodes.Employee)
  def hasPermission(code: String): Boolean = isSuperAdmin || permissions.contains(code)

final case class PagedResult[T](
  items: Seq[T],
  page: Int,
  pageSize: Int,
  total: Long
)
