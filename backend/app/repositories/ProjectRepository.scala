package repositories

import anorm.*
import anorm.SqlParser.*
import models.{ApprovalStatus, PagedResult, Project, ProjectMember, ProjectMemberStat, ProjectStatus}
import play.api.db.Database

import java.time.{Instant, LocalDate}
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class ProjectRepository @Inject()(db: Database):

  private val baseSelect =
    """
      |SELECT p.id, p.name, p.description, p.start_date, p.end_date,
      |       p.manager_id, m.full_name AS manager_name, p.status,
      |       p.approval_status, p.approved_by, ap.full_name AS approved_by_name,
      |       p.approved_at, p.rejection_reason,
      |       p.created_by, p.created_at, p.updated_at, p.archived_at,
      |       (SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.id) AS member_count,
      |       (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'TODO') AS todo_count,
      |       (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'DOING') AS doing_count,
      |       (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'DONE') AS done_count
      |FROM projects p
      |LEFT JOIN users m ON m.id = p.manager_id
      |LEFT JOIN users ap ON ap.id = p.approved_by
      |""".stripMargin

  private val projectParser: RowParser[Project] =
    (get[UUID]("id") ~
      get[String]("name") ~
      get[String]("description") ~
      get[Option[LocalDate]]("start_date") ~
      get[Option[LocalDate]]("end_date") ~
      get[Option[UUID]]("manager_id") ~
      get[Option[String]]("manager_name") ~
      get[String]("status") ~
      get[String]("approval_status") ~
      get[Option[UUID]]("approved_by") ~
      get[Option[String]]("approved_by_name") ~
      get[Option[Instant]]("approved_at") ~
      get[Option[String]]("rejection_reason") ~
      get[UUID]("created_by") ~
      get[Long]("member_count") ~
      get[Long]("todo_count") ~
      get[Long]("doing_count") ~
      get[Long]("done_count") ~
      get[Instant]("created_at") ~
      get[Instant]("updated_at") ~
      get[Option[Instant]]("archived_at")).map {
      case id ~ name ~ desc ~ sd ~ ed ~ mgrId ~ mgrName ~ st ~ apSt ~ apBy ~ apName ~ apAt ~ rej ~ cb ~ mc ~ todo ~ doing ~ done ~ cr ~ up ~ arch =>
        Project(
          id, name, desc, sd, ed, mgrId, mgrName,
          ProjectStatus.fromString(st).getOrElse(ProjectStatus.Planning),
          ApprovalStatus.fromString(apSt).getOrElse(ApprovalStatus.PendingApproval),
          apBy, apName, apAt, rej,
          cb, mc.toInt, todo.toInt, doing.toInt, done.toInt, cr, up, arch
        )
    }

  private val memberParser: RowParser[ProjectMember] =
    (get[UUID]("project_id") ~
      get[UUID]("user_id") ~
      get[String]("email") ~
      get[String]("full_name") ~
      get[String]("roles_csv") ~
      get[Boolean]("is_active") ~
      get[UUID]("added_by") ~
      get[Instant]("joined_at")).map {
      case pid ~ uid ~ email ~ name ~ rolesCsv ~ active ~ addedBy ~ joined =>
        val roles = if rolesCsv.isEmpty then Seq.empty else rolesCsv.split(",").toSeq.filter(_.nonEmpty)
        ProjectMember(pid, uid, email, name, roles, active, addedBy, joined)
    }

  def findById(id: UUID): Option[Project] =
    db.withConnection { implicit conn =>
      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.singleOpt)
    }

  def list(
    page: Int,
    pageSize: Int,
    search: Option[String],
    status: Option[ProjectStatus],
    managedBy: Option[UUID],
    memberUserId: Option[UUID],
    approvalStatus: Option[ApprovalStatus] = None,
    onlyApprovedForMember: Boolean = false
  ): PagedResult[Project] =
    db.withConnection { implicit conn =>
      val where  = scala.collection.mutable.ListBuffer[String]("1=1")
      val params = scala.collection.mutable.ListBuffer[NamedParameter]()

      search.map(_.trim).filter(_.nonEmpty).foreach { s =>
        where += "(p.name ILIKE {search} OR p.description ILIKE {search})"
        params += ("search" -> s"%$s%")
      }
      status.foreach { st =>
        where += "p.status = {status}"
        params += ("status" -> st.value)
      }
      approvalStatus.foreach { ap =>
        where += "p.approval_status = {approvalStatus}"
        params += ("approvalStatus" -> ap.value)
      }
      (managedBy, memberUserId) match
        case (Some(mgr), Some(mem)) =>
          where += "(p.manager_id = {mgr}::uuid OR (p.approval_status = 'APPROVED' AND EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = {mem}::uuid)))"
          params += ("mgr" -> mgr.toString)
          params += ("mem" -> mem.toString)
        case (Some(mgr), None) =>
          where += "p.manager_id = {mgr}::uuid"
          params += ("mgr" -> mgr.toString)
        case (None, Some(mem)) =>
          val approvalClause = if onlyApprovedForMember then " AND p.approval_status = 'APPROVED'" else ""
          where += s"EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = {mem}::uuid)$approvalClause"
          params += ("mem" -> mem.toString)
        case _ => ()

      val whereSql = where.mkString(" AND ")
      val offset   = (page - 1) * pageSize

      val total = SQL(s"SELECT COUNT(*) FROM projects p WHERE $whereSql")
        .on(params.toSeq*)
        .as(scalar[Long].single)

      val pagedParams: Seq[NamedParameter] = params.toSeq ++ Seq[NamedParameter]("limit" -> pageSize, "offset" -> offset)
      val items = SQL(s"$baseSelect WHERE $whereSql ORDER BY p.created_at DESC LIMIT {limit} OFFSET {offset}")
        .on(pagedParams*)
        .as(projectParser.*)

      PagedResult(items, page, pageSize, total)
    }

  def create(
    name: String,
    description: String,
    startDate: Option[LocalDate],
    endDate: Option[LocalDate],
    managerId: Option[UUID],
    status: ProjectStatus,
    createdBy: UUID,
    approvalStatus: ApprovalStatus = ApprovalStatus.PendingApproval,
    approvedBy: Option[UUID] = None,
    initialMemberIds: Seq[UUID] = Seq.empty
  ): Project =
    db.withTransaction { implicit conn =>
      val approvedAtExpr = if approvalStatus == ApprovalStatus.Approved then "NOW()" else "NULL"
      val id = SQL(
        s"""
           |INSERT INTO projects (
           |  name, description, start_date, end_date, manager_id, status,
           |  approval_status, approved_by, approved_at, created_by
           |)
           |VALUES (
           |  {name}, {description}, {startDate}, {endDate}, {managerId}::uuid, {status},
           |  {approvalStatus}, {approvedBy}::uuid, $approvedAtExpr, {createdBy}::uuid
           |)
           |RETURNING id
           |""".stripMargin
      )
        .on(
          "name"           -> name,
          "description"    -> description,
          "startDate"      -> startDate,
          "endDate"        -> endDate,
          "managerId"      -> managerId.map(_.toString),
          "status"         -> status.value,
          "approvalStatus" -> approvalStatus.value,
          "approvedBy"     -> approvedBy.map(_.toString),
          "createdBy"      -> createdBy.toString
        )
        .as(scalar[UUID].single)

      initialMemberIds.distinct.foreach { uid =>
        SQL"""
          INSERT INTO project_members (project_id, user_id, added_by)
          SELECT $id::uuid, u.id, $createdBy::uuid
          FROM users u
          WHERE u.id = $uid::uuid AND u.is_active = TRUE
          ON CONFLICT (project_id, user_id) DO NOTHING
        """.executeUpdate()
      }

      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.single)
    }

  def approve(id: UUID, approvedBy: UUID): Project =
    db.withConnection { implicit conn =>
      SQL"""
        UPDATE projects
        SET approval_status = 'APPROVED',
            approved_by = $approvedBy::uuid,
            approved_at = NOW(),
            rejection_reason = NULL
        WHERE id = $id::uuid
      """.executeUpdate()

      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.single)
    }

  def reject(id: UUID, rejectedBy: UUID, reason: Option[String]): Project =
    db.withConnection { implicit conn =>
      SQL"""
        UPDATE projects
        SET approval_status = 'REJECTED',
            approved_by = $rejectedBy::uuid,
            approved_at = NOW(),
            rejection_reason = $reason
        WHERE id = $id::uuid
      """.executeUpdate()

      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.single)
    }

  def listPendingApproval(): Seq[Project] =
    db.withConnection { implicit conn =>
      SQL(s"$baseSelect WHERE p.approval_status = 'PENDING_APPROVAL' ORDER BY p.created_at DESC")
        .as(projectParser.*)
    }

  def countByApprovalStatus(approvalStatus: ApprovalStatus): Long =
    db.withConnection { implicit conn =>
      SQL"SELECT COUNT(*) FROM projects WHERE approval_status = ${approvalStatus.value}".as(scalar[Long].single)
    }

  def update(
    id: UUID,
    name: String,
    description: String,
    startDate: Option[LocalDate],
    endDate: Option[LocalDate],
    status: ProjectStatus
  ): Project =
    db.withConnection { implicit conn =>
      val archivedSql = if status == ProjectStatus.Archived then "COALESCE(archived_at, NOW())" else "NULL"
      SQL(
        s"""
           |UPDATE projects
           |SET name = {name}, description = {description}, start_date = {startDate},
           |    end_date = {endDate}, status = {status}, archived_at = $archivedSql
           |WHERE id = {id}::uuid
           |""".stripMargin
      )
        .on(
          "name"        -> name,
          "description" -> description,
          "startDate"   -> startDate,
          "endDate"     -> endDate,
          "status"      -> status.value,
          "id"          -> id.toString
        )
        .executeUpdate()

      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.single)
    }

  def assignManager(id: UUID, managerId: UUID): Project =
    db.withConnection { implicit conn =>
      SQL"UPDATE projects SET manager_id = $managerId::uuid WHERE id = $id::uuid".executeUpdate()
      SQL(s"$baseSelect WHERE p.id = {id}::uuid")
        .on("id" -> id.toString)
        .as(projectParser.single)
    }

  def listMembers(projectId: UUID): Seq[ProjectMember] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT pm.project_id, pm.user_id, u.email, u.full_name, u.is_active,
               pm.added_by, pm.joined_at,
               COALESCE((
                 SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE ur.user_id = u.id
               ), '') AS roles_csv
        FROM project_members pm
        JOIN users u ON u.id = pm.user_id
        WHERE pm.project_id = $projectId::uuid
        ORDER BY u.full_name ASC
      """.as(memberParser.*)
    }

  def isMember(projectId: UUID, userId: UUID): Boolean =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT EXISTS (
          SELECT 1 FROM project_members
          WHERE project_id = $projectId::uuid AND user_id = $userId::uuid
        )
      """.as(scalar[Boolean].single)
    }

  def addMember(projectId: UUID, userId: UUID, addedBy: UUID): Unit =
    db.withConnection { implicit conn =>
      SQL"""
        INSERT INTO project_members (project_id, user_id, added_by)
        VALUES ($projectId::uuid, $userId::uuid, $addedBy::uuid)
        ON CONFLICT (project_id, user_id) DO NOTHING
      """.executeUpdate()
    }

  def removeMember(projectId: UUID, userId: UUID): Int =
    db.withConnection { implicit conn =>
      SQL"""
        DELETE FROM project_members
        WHERE project_id = $projectId::uuid AND user_id = $userId::uuid
      """.executeUpdate()
    }

  def deleteProject(projectId: UUID): (Int, Int) =
    db.withTransaction { implicit conn =>
      SQL"DELETE FROM task_history WHERE project_id = $projectId::uuid".executeUpdate()
      SQL"""
        DELETE FROM task_assignments
        WHERE task_id IN (SELECT id FROM tasks WHERE project_id = $projectId::uuid)
      """.executeUpdate()
      val deletedTasks   = SQL"DELETE FROM tasks WHERE project_id = $projectId::uuid".executeUpdate()
      val deletedMembers = SQL"DELETE FROM project_members WHERE project_id = $projectId::uuid".executeUpdate()
      SQL"DELETE FROM projects WHERE id = $projectId::uuid".executeUpdate()
      (deletedTasks, deletedMembers)
    }

  def countAll(): Long =
    db.withConnection { implicit conn =>
      SQL"SELECT COUNT(*) FROM projects".as(scalar[Long].single)
    }

  def countByStatus(status: ProjectStatus): Long =
    db.withConnection { implicit conn =>
      SQL"SELECT COUNT(*) FROM projects WHERE status = ${status.value}".as(scalar[Long].single)
    }

  def listAllSummaries(limit: Int = 20): Seq[Project] =
    db.withConnection { implicit conn =>
      SQL(s"$baseSelect ORDER BY p.updated_at DESC LIMIT {limit}")
        .on("limit" -> limit)
        .as(projectParser.*)
    }

  def listForManager(managerId: UUID): Seq[Project] =
    db.withConnection { implicit conn =>
      SQL(s"$baseSelect WHERE p.manager_id = {mgr}::uuid ORDER BY p.updated_at DESC")
        .on("mgr" -> managerId.toString)
        .as(projectParser.*)
    }

  def listForMember(userId: UUID): Seq[Project] =
    db.withConnection { implicit conn =>
      SQL(
        s"""$baseSelect
           |WHERE p.approval_status = 'APPROVED'
           |  AND EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = {uid}::uuid)
           |ORDER BY p.updated_at DESC""".stripMargin
      )
        .on("uid" -> userId.toString)
        .as(projectParser.*)
    }

  private val memberStatParser: RowParser[ProjectMemberStat] =
    (get[UUID]("user_id") ~
      get[String]("full_name") ~
      get[String]("email") ~
      get[String]("roles_csv") ~
      get[Boolean]("is_active") ~
      get[Long]("todo_count") ~
      get[Long]("doing_count") ~
      get[Long]("done_count") ~
      get[Long]("overdue_count")).map {
      case uid ~ name ~ email ~ rolesCsv ~ active ~ todo ~ doing ~ done ~ overdue =>
        val roles   = if rolesCsv.isEmpty then Seq.empty else rolesCsv.split(",").toSeq.filter(_.nonEmpty)
        val pending = (todo + doing).toInt
        val total   = (todo + doing + done).toInt
        val pct     = if total == 0 then 0 else Math.round((done.toDouble / total.toDouble) * 100.0).toInt
        ProjectMemberStat(uid, name, email, roles, active, todo.toInt, doing.toInt, done.toInt, pending, overdue.toInt, total, pct)
    }

  def getMemberStats(projectId: UUID): (Seq[ProjectMemberStat], Int) =
    db.withConnection { implicit conn =>
      val stats = SQL"""
        SELECT u.id AS user_id,
               u.full_name,
               u.email,
               u.is_active,
               COALESCE((
                 SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE ur.user_id = u.id
               ), '') AS roles_csv,
               COUNT(t.id) FILTER (WHERE t.status = 'TODO') AS todo_count,
               COUNT(t.id) FILTER (WHERE t.status = 'DOING') AS doing_count,
               COUNT(t.id) FILTER (WHERE t.status = 'DONE') AS done_count,
               COUNT(t.id) FILTER (WHERE t.status <> 'DONE' AND t.due_date IS NOT NULL AND t.due_date < CURRENT_DATE) AS overdue_count
        FROM project_members pm
        JOIN users u ON u.id = pm.user_id
        LEFT JOIN task_assignments ta ON ta.user_id = u.id AND ta.is_primary = TRUE
        LEFT JOIN tasks t ON t.id = ta.task_id AND t.project_id = pm.project_id
        WHERE pm.project_id = $projectId::uuid
        GROUP BY u.id, u.full_name, u.email, u.is_active
        ORDER BY u.full_name ASC
      """.as(memberStatParser.*)

      val unassigned = SQL"""
        SELECT COUNT(*)
        FROM tasks t
        WHERE t.project_id = $projectId::uuid
          AND NOT EXISTS (
            SELECT 1 FROM task_assignments ta
            WHERE ta.task_id = t.id AND ta.is_primary = TRUE
          )
      """.as(scalar[Long].single).toInt

      (stats, unassigned)
    }
