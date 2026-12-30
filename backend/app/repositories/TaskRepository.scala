package repositories

import anorm.*
import anorm.SqlParser.*
import errors.{ConflictException, NotFoundException}
import models.{TaskHistoryEntry, TaskPriority, TaskRecord, TaskStatus}
import org.postgresql.util.PSQLException
import play.api.db.Database
import play.api.libs.json.Json

import java.time.{Instant, LocalDate}
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class TaskRepository @Inject()(
  db: Database,
  auditRepo: AuditRepository
):

  private val baseSelect =
    """
      |SELECT t.id, t.project_id, p.name AS project_name, t.title, t.description,
      |       ta.user_id AS assignee_id, au.full_name AS assignee_name, au.email AS assignee_email,
      |       t.created_by, cu.full_name AS created_by_name,
      |       t.priority, t.status, t.start_date, t.due_date, t.completed_at,
      |       t.version, t.created_at, t.updated_at
      |FROM tasks t
      |JOIN projects p ON p.id = t.project_id
      |LEFT JOIN task_assignments ta ON ta.task_id = t.id AND ta.is_primary = TRUE
      |LEFT JOIN users au ON au.id = ta.user_id
      |LEFT JOIN users cu ON cu.id = t.created_by
      |""".stripMargin

  private val taskParser: RowParser[TaskRecord] =
    (get[UUID]("id") ~
      get[UUID]("project_id") ~
      get[String]("project_name") ~
      get[String]("title") ~
      get[String]("description") ~
      get[Option[UUID]]("assignee_id") ~
      get[Option[String]]("assignee_name") ~
      get[Option[String]]("assignee_email") ~
      get[UUID]("created_by") ~
      get[Option[String]]("created_by_name") ~
      get[String]("priority") ~
      get[String]("status") ~
      get[Option[LocalDate]]("start_date") ~
      get[Option[LocalDate]]("due_date") ~
      get[Option[Instant]]("completed_at") ~
      get[Int]("version") ~
      get[Instant]("created_at") ~
      get[Instant]("updated_at")).map {
      case id ~ pid ~ pname ~ title ~ desc ~ aid ~ aname ~ aemail ~ cb ~ cbname ~ prio ~ st ~ sd ~ dd ~ comp ~ ver ~ cr ~ up =>
        TaskRecord(
          id, pid, pname, title, desc, aid, aname, aemail, cb, cbname,
          TaskPriority.fromString(prio).getOrElse(TaskPriority.Medium),
          TaskStatus.fromString(st).getOrElse(TaskStatus.Todo),
          sd, dd, comp, ver, cr, up
        )
    }

  private val historyParser: RowParser[TaskHistoryEntry] =
    (get[UUID]("id") ~
      get[UUID]("task_id") ~
      get[UUID]("project_id") ~
      get[UUID]("changed_by") ~
      get[Option[String]]("changed_by_name") ~
      get[Option[String]]("from_status") ~
      get[String]("to_status") ~
      get[Option[String]]("note") ~
      get[Instant]("changed_at")).map {
      case id ~ tid ~ pid ~ cby ~ cname ~ from ~ to ~ note ~ at =>
        TaskHistoryEntry(id, tid, pid, cby, cname, from, to, note, at)
    }

  def findById(id: UUID): Option[TaskRecord] =
    db.withConnection { implicit conn =>
      SQL(s"$baseSelect WHERE t.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(taskParser.singleOpt)
    }

  def listByProject(
    projectId: UUID,
    status: Option[TaskStatus],
    priority: Option[TaskPriority],
    assigneeId: Option[UUID],
    search: Option[String]
  ): Seq[TaskRecord] =
    db.withConnection { implicit conn =>
      val where  = scala.collection.mutable.ListBuffer[String]("t.project_id = {projectId}::uuid")
      val params = scala.collection.mutable.ListBuffer[NamedParameter]("projectId" -> projectId.toString)

      status.foreach { st =>
        where += "t.status = {status}"
        params += ("status" -> st.value)
      }
      priority.foreach { pr =>
        where += "t.priority = {priority}"
        params += ("priority" -> pr.value)
      }
      assigneeId.foreach { aid =>
        where += "ta.user_id = {assigneeId}::uuid"
        params += ("assigneeId" -> aid.toString)
      }
      search.map(_.trim).filter(_.nonEmpty).foreach { s =>
        where += "(t.title ILIKE {search} OR t.description ILIKE {search})"
        params += ("search" -> s"%$s%")
      }

      val whereSql = where.mkString(" AND ")
      SQL(
        s"""$baseSelect
           |WHERE $whereSql
           |ORDER BY
           |  CASE t.priority WHEN 'URGENT' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'MEDIUM' THEN 3 ELSE 4 END,
           |  t.due_date ASC NULLS LAST,
           |  t.created_at DESC
           |""".stripMargin
      )
        .on(params.toSeq*)
        .as(taskParser.*)
    }

  def create(
    projectId: UUID,
    title: String,
    description: String,
    assigneeId: Option[UUID],
    createdBy: UUID,
    priority: TaskPriority,
    startDate: Option[LocalDate],
    dueDate: Option[LocalDate],
    ipAddress: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    db.withTransaction { implicit conn =>
      val taskId = SQL"""
        INSERT INTO tasks (project_id, title, description, created_by, priority, status, start_date, due_date)
        VALUES ($projectId::uuid, $title, $description, $createdBy::uuid, ${priority.value}, 'TODO', $startDate, $dueDate)
        RETURNING id
      """.as(scalar[UUID].single)

      assigneeId.foreach { uid =>
        SQL"""
          INSERT INTO task_assignments (task_id, user_id, is_primary, assigned_by)
          VALUES ($taskId::uuid, $uid::uuid, TRUE, $createdBy::uuid)
        """.executeUpdate()
      }

      SQL"""
        INSERT INTO task_history (task_id, project_id, changed_by, from_status, to_status, note)
        VALUES ($taskId::uuid, $projectId::uuid, $createdBy::uuid, NULL, 'TODO', 'Task created')
      """.executeUpdate()

      auditRepo.recordInTx(
        Some(createdBy),
        "TASK_CREATED",
        "task",
        Some(taskId),
        Json.obj("projectId" -> projectId.toString, "title" -> title, "priority" -> priority.value),
        ipAddress,
        userAgent
      )

      SQL(s"$baseSelect WHERE t.id = {id}::uuid")
        .on("id" -> taskId.toString)
        .as(taskParser.single)
    }

  def update(
    taskId: UUID,
    title: String,
    description: String,
    assigneeId: Option[UUID],
    priority: TaskPriority,
    startDate: Option[LocalDate],
    dueDate: Option[LocalDate],
    updatedBy: UUID,
    ipAddress: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    db.withTransaction { implicit conn =>
      SQL"""
        UPDATE tasks
        SET title = $title, description = $description, priority = ${priority.value},
            start_date = $startDate, due_date = $dueDate, version = version + 1
        WHERE id = $taskId::uuid
      """.executeUpdate()

      SQL"DELETE FROM task_assignments WHERE task_id = $taskId::uuid".executeUpdate()
      assigneeId.foreach { uid =>
        SQL"""
          INSERT INTO task_assignments (task_id, user_id, is_primary, assigned_by)
          VALUES ($taskId::uuid, $uid::uuid, TRUE, $updatedBy::uuid)
        """.executeUpdate()
      }

      val updated = SQL(s"$baseSelect WHERE t.id = {id}::uuid")
        .on("id" -> taskId.toString)
        .as(taskParser.single)

      auditRepo.recordInTx(
        Some(updatedBy),
        "TASK_UPDATED",
        "task",
        Some(taskId),
        Json.obj("title" -> title, "priority" -> priority.value, "assigneeId" -> assigneeId.map(_.toString)),
        ipAddress,
        userAgent
      )
      updated
    }

  /**
   * Atomically transitions a task's status while strictly enforcing:
   *  1) Project-row pessimistic lock (SELECT ... FOR UPDATE) to prevent race conditions
   *  2) Optional optimistic version check
   *  3) Explicit check for an existing DOING task in the same project -> HTTP 409 Conflict
   *  4) PostgreSQL partial unique index uq_tasks_one_doing_per_project (SQLSTATE 23505) as defense-in-depth
   *  5) Immutable task_history + audit_logs entries inside the same transaction
   */
  def transitionStatus(
    projectId: UUID,
    taskId: UUID,
    toStatus: TaskStatus,
    expectedVersion: Option[Int],
    note: Option[String],
    actorId: UUID,
    isManagerOrSuperAdmin: Boolean,
    ipAddress: Option[String],
    userAgent: Option[String]
  ): TaskRecord =
    try
      db.withTransaction { implicit conn =>
        // Lock the project row first so simultaneous transitions in this project serialize cleanly
        val lockedProject = SQL"SELECT id FROM projects WHERE id = $projectId::uuid FOR UPDATE"
          .as(scalar[UUID].singleOpt)
        if lockedProject.isEmpty then
          throw new NotFoundException("Project not found")

        // Lock the target task row
        val currentRow = SQL"""
          SELECT status, version FROM tasks
          WHERE id = $taskId::uuid AND project_id = $projectId::uuid
          FOR UPDATE
        """.as((get[String]("status") ~ get[Int]("version")).singleOpt)
          .getOrElse(throw new NotFoundException("Task not found"))

        val currentStatusRaw ~ currentVersion = currentRow
        val fromStatus = TaskStatus.fromString(currentStatusRaw).getOrElse(TaskStatus.Todo)

        expectedVersion.foreach { v =>
          if v != currentVersion then
            throw new ConflictException(
              "Task was modified by another user. Please refresh the board and try again.",
              "OPTIMISTIC_LOCK_CONFLICT",
              Json.obj("currentVersion" -> currentVersion)
            )
        }

        if !TaskStatus.isAllowedTransition(fromStatus, toStatus, isManagerOrSuperAdmin) then
          throw new ConflictException(
            s"Transition from ${fromStatus.value} to ${toStatus.value} is not allowed for your role.",
            "INVALID_STATUS_TRANSITION",
            Json.obj("fromStatus" -> fromStatus.value, "toStatus" -> toStatus.value)
          )

        if fromStatus != toStatus then
          if toStatus == TaskStatus.Doing then
            val blocking = SQL"""
              SELECT t.id, t.title, au.full_name AS assignee_name
              FROM tasks t
              LEFT JOIN task_assignments ta ON ta.task_id = t.id AND ta.is_primary = TRUE
              LEFT JOIN users au ON au.id = ta.user_id
              WHERE t.project_id = $projectId::uuid
                AND t.status = 'DOING'
                AND t.id <> $taskId::uuid
              LIMIT 1
            """.as((get[UUID]("id") ~ get[String]("title") ~ get[Option[String]]("assignee_name")).singleOpt)

            blocking.foreach { case bId ~ bTitle ~ bAssignee =>
              throw new ConflictException(
                s"Only one task can be in DOING status per project. '$bTitle' is currently active.",
                "ONE_DOING_TASK_PER_PROJECT",
                Json.obj(
                  "blockingTaskId"    -> bId.toString,
                  "blockingTaskTitle" -> bTitle,
                  "blockingAssignee"  -> bAssignee.getOrElse("Unassigned")
                )
              )
            }

          val completedAtExpr = if toStatus == TaskStatus.Done then "NOW()" else "NULL"
          SQL(
            s"""
               |UPDATE tasks
               |SET status = {status}, completed_at = $completedAtExpr, version = version + 1
               |WHERE id = {taskId}::uuid
               |""".stripMargin
          )
            .on("status" -> toStatus.value, "taskId" -> taskId.toString)
            .executeUpdate()

          SQL"""
            INSERT INTO task_history (task_id, project_id, changed_by, from_status, to_status, note)
            VALUES ($taskId::uuid, $projectId::uuid, $actorId::uuid, ${fromStatus.value}, ${toStatus.value}, $note)
          """.executeUpdate()

          auditRepo.recordInTx(
            Some(actorId),
            "TASK_STATUS_CHANGED",
            "task",
            Some(taskId),
            Json.obj(
              "projectId"  -> projectId.toString,
              "fromStatus" -> fromStatus.value,
              "toStatus"   -> toStatus.value,
              "note"       -> note
            ),
            ipAddress,
            userAgent
          )

        SQL(s"$baseSelect WHERE t.id = {id}::uuid")
          .on("id" -> taskId.toString)
          .as(taskParser.single)
      }
    catch
      case ex: PSQLException if Option(ex.getSQLState).contains("23505") =>
        throw new ConflictException(
          "Another task in this project is already in DOING status. Complete or pause it first.",
          "ONE_DOING_TASK_PER_PROJECT"
        )

  def listHistory(taskId: UUID): Seq[TaskHistoryEntry] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT th.id, th.task_id, th.project_id, th.changed_by, u.full_name AS changed_by_name,
               th.from_status, th.to_status, th.note, th.changed_at
        FROM task_history th
        LEFT JOIN users u ON u.id = th.changed_by
        WHERE th.task_id = $taskId::uuid
        ORDER BY th.changed_at DESC
      """.as(historyParser.*)
    }

  def listAssignedToUser(userId: UUID): Seq[TaskRecord] =
    db.withConnection { implicit conn =>
      SQL(
        s"""$baseSelect
           |WHERE ta.user_id = {uid}::uuid
           |  AND p.approval_status = 'APPROVED'
           |ORDER BY t.updated_at DESC
           |""".stripMargin
      )
        .on("uid" -> userId.toString)
        .as(taskParser.*)
    }

  def countByStatusForManager(managerId: UUID): Map[String, Long] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT t.status, COUNT(*) AS cnt
        FROM tasks t
        JOIN projects p ON p.id = t.project_id
        WHERE p.manager_id = $managerId::uuid
        GROUP BY t.status
      """.as((get[String]("status") ~ get[Long]("cnt")).*)
        .map { case s ~ c => s -> c }.toMap
    }

  def countByStatusGlobal(): Map[String, Long] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT status, COUNT(*) AS cnt
        FROM tasks
        GROUP BY status
      """.as((get[String]("status") ~ get[Long]("cnt")).*)
        .map { case s ~ c => s -> c }.toMap
    }
