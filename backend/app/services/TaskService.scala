package services

import cache.ValkeyCacheService
import config.ValidationUtil
import dtos.{CreateTaskRequest, UpdateTaskRequest, UpdateTaskStatusRequest}
import errors.{BadRequestException, ForbiddenException, NotFoundException}
import models.*
import repositories.{ProjectRepository, TaskRepository}

import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class TaskService @Inject()(
  taskRepo: TaskRepository,
  projectRepo: ProjectRepository,
  projectService: ProjectService,
  valkey: ValkeyCacheService
):

  def listProjectTasks(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    statusRaw: Option[String],
    priorityRaw: Option[String],
    assigneeIdRaw: Option[String],
    search: Option[String]
  ): Seq[TaskRecord] =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    projectService.ensureCanView(actor, project)

    val statusOpt = statusRaw.map(_.trim).filter(_.nonEmpty).map { s =>
      TaskStatus.fromString(s).getOrElse(throw new BadRequestException(s"Invalid task status: $s", "VALIDATION_ERROR"))
    }
    val priorityOpt = priorityRaw.map(_.trim).filter(_.nonEmpty).map { p =>
      TaskPriority.fromString(p).getOrElse(throw new BadRequestException(s"Invalid task priority: $p", "VALIDATION_ERROR"))
    }
    val assigneeOpt = assigneeIdRaw.map(_.trim).filter(_.nonEmpty).map(s => ValidationUtil.parseUuid(s, "assigneeId"))
    taskRepo.listByProject(projectId, statusOpt, priorityOpt, assigneeOpt, search)

  def getTask(actor: AuthenticatedPrincipal, taskId: UUID): TaskRecord =
    val task = taskRepo.findById(taskId).getOrElse(throw new NotFoundException("Task not found"))
    val project = projectRepo.findById(task.projectId).getOrElse(throw new NotFoundException("Project not found"))
    projectService.ensureCanView(actor, project)
    task

  def createTask(
    actor: AuthenticatedPrincipal,
    projectId: UUID,
    req: CreateTaskRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    val project = projectRepo.findById(projectId).getOrElse(throw new NotFoundException("Project not found"))
    if !(actor.isSuperAdmin || project.managerId.contains(actor.userId)) then
      throw new ForbiddenException("Only the assigned Project Manager or Super Admin can create tasks for this project")

    val title = ValidationUtil.requireNonBlank(req.title, "title", 200)
    val desc  = req.description.map(_.trim).getOrElse("")
    ValidationUtil.validateDateRange(req.startDate, req.dueDate, "startDate", "dueDate")

    val priority = req.priority.map { p =>
      TaskPriority.fromString(p).getOrElse(throw new BadRequestException(s"Invalid task priority: $p", "VALIDATION_ERROR"))
    }.getOrElse(TaskPriority.Medium)

    req.assigneeId.foreach { aid =>
      if !projectRepo.isMember(projectId, aid) then
        throw new BadRequestException("Task assignee must be a member of this project", "ASSIGNEE_NOT_MEMBER")
    }

    val created = taskRepo.create(
      projectId, title, desc, req.assigneeId, actor.userId,
      priority, req.startDate, req.dueDate, clientIp, userAgent
    )
    valkey.invalidateProject(projectId, project.managerId, req.assigneeId.toSeq)
    created

  def updateTask(
    actor: AuthenticatedPrincipal,
    taskId: UUID,
    req: UpdateTaskRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    val existing = taskRepo.findById(taskId).getOrElse(throw new NotFoundException("Task not found"))
    val project  = projectRepo.findById(existing.projectId).getOrElse(throw new NotFoundException("Project not found"))
    if !(actor.isSuperAdmin || project.managerId.contains(actor.userId)) then
      throw new ForbiddenException("Only the assigned Project Manager or Super Admin can update task details")

    val title = ValidationUtil.requireNonBlank(req.title, "title", 200)
    val desc  = req.description.map(_.trim).getOrElse("")
    ValidationUtil.validateDateRange(req.startDate, req.dueDate, "startDate", "dueDate")

    val priority = req.priority.map { p =>
      TaskPriority.fromString(p).getOrElse(throw new BadRequestException(s"Invalid task priority: $p", "VALIDATION_ERROR"))
    }.getOrElse(existing.priority)

    req.assigneeId.foreach { aid =>
      if !projectRepo.isMember(existing.projectId, aid) then
        throw new BadRequestException("Task assignee must be a member of this project", "ASSIGNEE_NOT_MEMBER")
    }

    val updated = taskRepo.update(
      taskId, title, desc, req.assigneeId, priority,
      req.startDate, req.dueDate, actor.userId, clientIp, userAgent
    )
    val affected = (existing.assigneeId.toSeq ++ req.assigneeId.toSeq).distinct
    valkey.invalidateProject(existing.projectId, project.managerId, affected)
    updated

  def updateTaskStatus(
    actor: AuthenticatedPrincipal,
    taskId: UUID,
    req: UpdateTaskStatusRequest,
    clientIp: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    val existing = taskRepo.findById(taskId).getOrElse(throw new NotFoundException("Task not found"))
    val project  = projectRepo.findById(existing.projectId).getOrElse(throw new NotFoundException("Project not found"))

    val isManagerOrSuper = actor.isSuperAdmin || project.managerId.contains(actor.userId)
    val isAssignedEmployee =
      project.approvalStatus == ApprovalStatus.Approved &&
      existing.assigneeId.contains(actor.userId) &&
      projectRepo.isMember(existing.projectId, actor.userId)

    if !(isManagerOrSuper || isAssignedEmployee) then
      throw new ForbiddenException("You can only change the status of tasks assigned to you")

    val toStatus = TaskStatus.fromString(req.status).getOrElse(
      throw new BadRequestException(s"Invalid task status: ${req.status}", "VALIDATION_ERROR")
    )

    val noteOpt = req.note.map(_.trim).filter(_.nonEmpty).map(_.take(500))
    val updated = taskRepo.transitionStatus(
      projectId             = existing.projectId,
      taskId                = taskId,
      toStatus              = toStatus,
      expectedVersion       = req.version,
      note                  = noteOpt,
      actorId               = actor.userId,
      isManagerOrSuperAdmin = isManagerOrSuper,
      ipAddress             = clientIp,
      userAgent             = userAgent
    )
    val affected = (existing.assigneeId.toSeq :+ actor.userId).distinct
    valkey.invalidateProject(existing.projectId, project.managerId, affected)
    updated

  def getHistory(actor: AuthenticatedPrincipal, taskId: UUID): Seq[TaskHistoryEntry] =
    val task = taskRepo.findById(taskId).getOrElse(throw new NotFoundException("Task not found"))
    val project = projectRepo.findById(task.projectId).getOrElse(throw new NotFoundException("Project not found"))
    projectService.ensureCanView(actor, project)
    taskRepo.listHistory(taskId)
