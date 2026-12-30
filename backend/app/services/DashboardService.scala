package services

import cache.{CacheKeys, ValkeyCacheService}
import models.*
import play.api.libs.json.{JsObject, Json}
import repositories.{AuditRepository, ProjectRepository, TaskRepository, UserRepository}

import java.time.LocalDate
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class DashboardService @Inject()(
  userRepo: UserRepository,
  projectRepo: ProjectRepository,
  taskRepo: TaskRepository,
  auditRepo: AuditRepository,
  valkey: ValkeyCacheService
):
  import dtos.JsonFormats.given

  private val GlobalTtl = 60L

  def superAdminDashboard(): JsObject =
    valkey.getRaw(CacheKeys.dashboardSuperAdmin).flatMap(s => scala.util.Try(Json.parse(s).as[JsObject]).toOption)
      .getOrElse {
        val taskCounts = taskRepo.countByStatusGlobal()
        val recentActivity = auditRepo.list(1, 12, None, None, None).items
        val payload = Json.obj(
          "totalUsers"            -> userRepo.countAllActive(),
          "totalAdmins"           -> userRepo.countByRoleCode(RoleCodes.Admin),
          "totalProjectManagers"  -> userRepo.countByRoleCode(RoleCodes.ProjectManager),
          "totalEmployees"        -> userRepo.countByRoleCode(RoleCodes.Employee),
          "totalProjects"         -> projectRepo.countAll(),
          "pendingApprovalsCount" -> projectRepo.countByApprovalStatus(ApprovalStatus.PendingApproval),
          "activeProjects"        -> projectRepo.countByStatus(ProjectStatus.Active),
          "planningProjects"      -> projectRepo.countByStatus(ProjectStatus.Planning),
          "completedProjects"     -> projectRepo.countByStatus(ProjectStatus.Completed),
          "taskCounts" -> Json.obj(
            "todo"  -> taskCounts.getOrElse("TODO", 0L),
            "doing" -> taskCounts.getOrElse("DOING", 0L),
            "done"  -> taskCounts.getOrElse("DONE", 0L)
          ),
          "recentActivity" -> Json.toJson(recentActivity)
        )
        valkey.setRaw(CacheKeys.dashboardSuperAdmin, Json.stringify(payload), GlobalTtl)
        payload
      }

  def adminDashboard(): JsObject =
    valkey.getRaw(CacheKeys.dashboardAdmin).flatMap(s => scala.util.Try(Json.parse(s).as[JsObject]).toOption)
      .getOrElse {
        val projects = projectRepo.listAllSummaries(15)
        val pending  = projectRepo.listPendingApproval()
        val payload = Json.obj(
          "totalEmployees"       -> userRepo.countByRoleCode(RoleCodes.Employee),
          "totalProjectManagers" -> userRepo.countByRoleCode(RoleCodes.ProjectManager),
          "totalProjects"        -> projectRepo.countAll(),
          "pendingApprovalsCount"-> projectRepo.countByApprovalStatus(ApprovalStatus.PendingApproval),
          "activeProjects"       -> projectRepo.countByStatus(ProjectStatus.Active),
          "completedProjects"    -> projectRepo.countByStatus(ProjectStatus.Completed),
          "pendingApprovals"     -> Json.toJson(pending),
          "projects"             -> Json.toJson(projects)
        )
        valkey.setRaw(CacheKeys.dashboardAdmin, Json.stringify(payload), GlobalTtl)
        payload
      }

  def managerDashboard(managerId: UUID): JsObject =
    val key = CacheKeys.dashboardManager(managerId)
    valkey.getRaw(key).flatMap(s => scala.util.Try(Json.parse(s).as[JsObject]).toOption)
      .getOrElse {
        val projects   = projectRepo.listForManager(managerId)
        val taskCounts = taskRepo.countByStatusForManager(managerId)
        val todo       = taskCounts.getOrElse("TODO", 0L)
        val doing      = taskCounts.getOrElse("DOING", 0L)
        val done       = taskCounts.getOrElse("DONE", 0L)
        val members    = projects.map(_.memberCount).sum
        val payload = Json.obj(
          "myProjectsCount" -> projects.size,
          "totalMembers"    -> members,
          "totalTasks"      -> (todo + doing + done),
          "todoTasks"       -> todo,
          "doingTasks"      -> doing,
          "doneTasks"       -> done,
          "projects"        -> Json.toJson(projects)
        )
        valkey.setRaw(key, Json.stringify(payload), GlobalTtl)
        payload
      }

  def employeeDashboard(userId: UUID): JsObject =
    val key = CacheKeys.dashboardEmployee(userId)
    valkey.getRaw(key).flatMap(s => scala.util.Try(Json.parse(s).as[JsObject]).toOption)
      .getOrElse {
        val projects = projectRepo.listForMember(userId)
        val tasks    = taskRepo.listAssignedToUser(userId)
        val today    = LocalDate.now()
        val upcoming = tasks
          .filter(t => t.status != TaskStatus.Done && t.dueDate.exists(d => !d.isBefore(today)))
          .sortBy(_.dueDate.get)
          .take(8)
        val recent = tasks.take(8)

        val todoCount  = tasks.count(_.status == TaskStatus.Todo)
        val doingCount = tasks.count(_.status == TaskStatus.Doing)
        val doneCount  = tasks.count(_.status == TaskStatus.Done)

        val payload = Json.obj(
          "myProjectsCount"     -> projects.size,
          "assignedTasksCount"  -> tasks.size,
          "pendingCount"        -> (todoCount + doingCount),
          "todoCount"           -> todoCount,
          "doingCount"          -> doingCount,
          "doneCount"           -> doneCount,
          "projects"            -> Json.toJson(projects),
          "upcomingDeadlines"   -> Json.toJson(upcoming),
          "recentlyUpdated"     -> Json.toJson(recent)
        )
        valkey.setRaw(key, Json.stringify(payload), GlobalTtl)
        payload
      }
