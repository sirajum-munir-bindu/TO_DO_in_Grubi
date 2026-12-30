package repositories

import anorm.*
import anorm.SqlParser.*
import models.{PagedResult, User, UserWithRoles}
import play.api.db.Database

import java.sql.Connection
import java.time.Instant
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class UserRepository @Inject()(db: Database):

  private val userParser: RowParser[User] =
    (get[UUID]("id") ~
      get[String]("email") ~
      get[String]("full_name") ~
      get[String]("password_hash") ~
      get[Boolean]("is_active") ~
      get[Option[Instant]]("last_login_at") ~
      get[Instant]("created_at") ~
      get[Instant]("updated_at") ~
      get[Option[Instant]]("deleted_at")).map {
      case id ~ email ~ name ~ hash ~ active ~ lastLogin ~ created ~ updated ~ deleted =>
        User(id, email, name, hash, active, lastLogin, created, updated, deleted)
    }

  def findByEmail(email: String): Option[User] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users
        WHERE LOWER(email) = LOWER($email)
      """.as(userParser.singleOpt)
    }

  def findById(id: UUID): Option[User] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users
        WHERE id = $id::uuid
      """.as(userParser.singleOpt)
    }

  def getRolesAndPermissionsInTx(userId: UUID)(using conn: Connection): (Seq[String], Set[String]) =
    val roles = SQL"""
      SELECT r.code
      FROM user_roles ur
      JOIN roles r ON r.id = ur.role_id
      WHERE ur.user_id = $userId::uuid
      ORDER BY r.code
    """.as(scalar[String].*)

    val perms = SQL"""
      SELECT DISTINCT p.code
      FROM user_roles ur
      JOIN role_permissions rp ON rp.role_id = ur.role_id
      JOIN permissions p ON p.id = rp.permission_id
      WHERE ur.user_id = $userId::uuid
    """.as(scalar[String].*).toSet

    (roles, perms)

  def getRolesAndPermissions(userId: UUID): (Seq[String], Set[String]) =
    db.withConnection { implicit conn =>
      getRolesAndPermissionsInTx(userId)
    }

  def findWithRolesById(id: UUID): Option[UserWithRoles] =
    db.withConnection { implicit conn =>
      val userOpt = SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users
        WHERE id = $id::uuid
      """.as(userParser.singleOpt)

      userOpt.map { u =>
        val (roles, perms) = getRolesAndPermissionsInTx(u.id)
        UserWithRoles(u.id, u.email, u.fullName, u.isActive, roles, perms, u.lastLoginAt, u.createdAt, u.updatedAt)
      }
    }

  def createUser(
    email: String,
    fullName: String,
    passwordHash: String,
    roleCodes: Seq[String],
    assignedBy: Option[UUID]
  ): UserWithRoles =
    db.withTransaction { implicit conn =>
      val id = SQL"""
        INSERT INTO users (email, full_name, password_hash, is_active)
        VALUES ($email, $fullName, $passwordHash, TRUE)
        RETURNING id
      """.as(scalar[UUID].single)

      assignRolesInTx(id, roleCodes, assignedBy)
      val (roles, perms) = getRolesAndPermissionsInTx(id)
      val u = SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users WHERE id = $id::uuid
      """.as(userParser.single)
      UserWithRoles(u.id, u.email, u.fullName, u.isActive, roles, perms, u.lastLoginAt, u.createdAt, u.updatedAt)
    }

  def assignRolesInTx(userId: UUID, roleCodes: Seq[String], assignedBy: Option[UUID])(using conn: Connection): Unit =
    SQL"DELETE FROM user_roles WHERE user_id = $userId::uuid".executeUpdate()
    roleCodes.distinct.foreach { code =>
      SQL"""
        INSERT INTO user_roles (user_id, role_id, assigned_by)
        SELECT $userId::uuid, r.id, $assignedBy::uuid
        FROM roles r
        WHERE r.code = $code
      """.executeUpdate()
    }

  def replaceRoles(userId: UUID, roleCodes: Seq[String], assignedBy: UUID): UserWithRoles =
    db.withTransaction { implicit conn =>
      assignRolesInTx(userId, roleCodes, Some(assignedBy))
      val (roles, perms) = getRolesAndPermissionsInTx(userId)
      val u = SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users WHERE id = $userId::uuid
      """.as(userParser.single)
      UserWithRoles(u.id, u.email, u.fullName, u.isActive, roles, perms, u.lastLoginAt, u.createdAt, u.updatedAt)
    }

  def updateUser(id: UUID, fullName: String, isActive: Option[Boolean]): UserWithRoles =
    db.withTransaction { implicit conn =>
      isActive match
        case Some(active) =>
          val deletedAtSql = if active then "NULL" else "COALESCE(deleted_at, NOW())"
          SQL(s"UPDATE users SET full_name = {fullName}, is_active = {isActive}, deleted_at = $deletedAtSql WHERE id = {id}::uuid")
            .on("fullName" -> fullName, "isActive" -> active, "id" -> id.toString)
            .executeUpdate()
        case None =>
          SQL"UPDATE users SET full_name = $fullName WHERE id = $id::uuid".executeUpdate()

      val (roles, perms) = getRolesAndPermissionsInTx(id)
      val u = SQL"""
        SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
        FROM users WHERE id = $id::uuid
      """.as(userParser.single)
      UserWithRoles(u.id, u.email, u.fullName, u.isActive, roles, perms, u.lastLoginAt, u.createdAt, u.updatedAt)
    }

  def deactivate(id: UUID): Unit =
    db.withConnection { implicit conn =>
      SQL"""
        UPDATE users
        SET is_active = FALSE, deleted_at = COALESCE(deleted_at, NOW())
        WHERE id = $id::uuid
      """.executeUpdate()
    }

  def permanentDelete(id: UUID, email: String): Either[String, Unit] =
    db.withTransaction { implicit conn =>
      val projectRefs = SQL"""
        SELECT COUNT(*) FROM projects
        WHERE created_by = $id::uuid OR manager_id = $id::uuid OR approved_by = $id::uuid
      """.as(scalar[Long].single)

      val taskRefs = SQL"SELECT COUNT(*) FROM tasks WHERE created_by = $id::uuid"
        .as(scalar[Long].single)

      val historyRefs = SQL"SELECT COUNT(*) FROM task_history WHERE changed_by = $id::uuid"
        .as(scalar[Long].single)

      val settingsRefs = SQL"SELECT COUNT(*) FROM system_settings WHERE updated_by = $id::uuid"
        .as(scalar[Long].single)

      val otherAssignRefs =
        SQL"SELECT COUNT(*) FROM project_members WHERE added_by = $id::uuid AND user_id <> $id::uuid".as(scalar[Long].single) +
        SQL"SELECT COUNT(*) FROM task_assignments WHERE assigned_by = $id::uuid AND user_id <> $id::uuid".as(scalar[Long].single) +
        SQL"SELECT COUNT(*) FROM user_roles WHERE assigned_by = $id::uuid AND user_id <> $id::uuid".as(scalar[Long].single)

      val parts = Seq(
        if projectRefs > 0 then Some(s"$projectRefs project(s)") else None,
        if taskRefs > 0 then Some(s"$taskRefs task(s)") else None,
        if historyRefs > 0 then Some(s"$historyRefs task history entry/entries") else None,
        if settingsRefs > 0 then Some(s"$settingsRefs system setting(s)") else None,
        if otherAssignRefs > 0 then Some(s"$otherAssignRefs assignment record(s)") else None
      ).flatten

      if parts.nonEmpty then
        Left(s"Cannot permanently delete: user is referenced by ${parts.mkString(", ")}. Use Deactivate instead to preserve records.")
      else
        // Preserve audit history integrity by detaching actor_id and recording deletedActorEmail in metadata
        SQL"""
          UPDATE audit_logs
          SET actor_id = NULL,
              metadata = metadata || jsonb_build_object('deletedActorEmail', $email)
          WHERE actor_id = $id::uuid
        """.executeUpdate()
        SQL"DELETE FROM refresh_tokens WHERE user_id = $id::uuid".executeUpdate()
        SQL"DELETE FROM task_assignments WHERE user_id = $id::uuid".executeUpdate()
        SQL"DELETE FROM project_members WHERE user_id = $id::uuid".executeUpdate()
        SQL"DELETE FROM user_roles WHERE user_id = $id::uuid".executeUpdate()
        SQL"DELETE FROM users WHERE id = $id::uuid".executeUpdate()
        Right(())
    }

  def recordLastLogin(id: UUID): Unit =
    db.withConnection { implicit conn =>
      SQL"UPDATE users SET last_login_at = NOW() WHERE id = $id::uuid".executeUpdate()
    }

  def list(
    page: Int,
    pageSize: Int,
    search: Option[String],
    roleFilter: Option[String],
    isActive: Option[Boolean],
    excludeRole: Option[String] = None
  ): PagedResult[UserWithRoles] =
    db.withConnection { implicit conn =>
      val where  = scala.collection.mutable.ListBuffer[String]("1=1")
      val params = scala.collection.mutable.ListBuffer[NamedParameter]()

      search.map(_.trim).filter(_.nonEmpty).foreach { s =>
        where += "(u.full_name ILIKE {search} OR u.email ILIKE {search})"
        params += ("search" -> s"%$s%")
      }
      isActive.foreach { a =>
        where += "u.is_active = {isActive}"
        params += ("isActive" -> a)
      }
      roleFilter.map(_.trim.toUpperCase).filter(_.nonEmpty).foreach { r =>
        where += """EXISTS (
                   |  SELECT 1 FROM user_roles ur2
                   |  JOIN roles r2 ON r2.id = ur2.role_id
                   |  WHERE ur2.user_id = u.id AND r2.code = {roleFilter}
                   |)""".stripMargin
        params += ("roleFilter" -> r)
      }
      excludeRole.foreach { ex =>
        where += """NOT EXISTS (
                   |  SELECT 1 FROM user_roles ur3
                   |  JOIN roles r3 ON r3.id = ur3.role_id
                   |  WHERE ur3.user_id = u.id AND r3.code = {excludeRole}
                   |)""".stripMargin
        params += ("excludeRole" -> ex)
      }

      val whereSql = where.mkString(" AND ")
      val offset   = (page - 1) * pageSize

      val total = SQL(s"SELECT COUNT(*) FROM users u WHERE $whereSql")
        .on(params.toSeq*)
        .as(scalar[Long].single)

      val pagedParams: Seq[NamedParameter] = params.toSeq ++ Seq[NamedParameter]("limit" -> pageSize, "offset" -> offset)
      val users = SQL(
        s"""
           |SELECT u.id, u.email, u.full_name, u.password_hash, u.is_active,
           |       u.last_login_at, u.created_at, u.updated_at, u.deleted_at
           |FROM users u
           |WHERE $whereSql
           |ORDER BY u.created_at DESC
           |LIMIT {limit} OFFSET {offset}
           |""".stripMargin
      )
        .on(pagedParams*)
        .as(userParser.*)

      val enriched = users.map { u =>
        val (roles, perms) = getRolesAndPermissionsInTx(u.id)
        UserWithRoles(u.id, u.email, u.fullName, u.isActive, roles, perms, u.lastLoginAt, u.createdAt, u.updatedAt)
      }

      PagedResult(enriched, page, pageSize, total)
    }

  def countByRoleCode(roleCode: String): Long =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT COUNT(DISTINCT u.id)
        FROM users u
        JOIN user_roles ur ON ur.user_id = u.id
        JOIN roles r ON r.id = ur.role_id
        WHERE r.code = $roleCode AND u.is_active = TRUE
      """.as(scalar[Long].single)
    }

  def countAllActive(): Long =
    db.withConnection { implicit conn =>
      SQL"SELECT COUNT(*) FROM users WHERE is_active = TRUE".as(scalar[Long].single)
    }

  def listAssignableEmployees(): Seq[(UUID, String, String, Seq[String])] =
    db.withConnection { implicit conn =>
      val parser = (get[UUID]("id") ~ get[String]("full_name") ~ get[String]("email") ~ get[String]("roles_csv")).map {
        case id ~ name ~ email ~ rolesCsv =>
          val roles = if rolesCsv.isEmpty then Seq.empty else rolesCsv.split(",").toSeq.filter(_.nonEmpty)
          (id, name, email, roles)
      }
      SQL"""
        SELECT u.id, u.full_name, u.email,
               COALESCE((
                 SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                 WHERE ur.user_id = u.id
               ), '') AS roles_csv
        FROM users u
        WHERE u.is_active = TRUE
          AND EXISTS (
            SELECT 1 FROM user_roles ur
            JOIN roles r ON r.id = ur.role_id
            WHERE ur.user_id = u.id AND r.code IN ('EMPLOYEE', 'PROJECT_MANAGER')
          )
        ORDER BY u.full_name ASC
      """.as(parser.*)
    }
