package repositories

import anorm.*
import anorm.SqlParser.*
import models.{Permission, Role}
import play.api.db.Database

import java.sql.Connection
import java.time.Instant
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class RoleRepository @Inject()(db: Database):

  private val permParser: RowParser[Permission] =
    (get[UUID]("id") ~
      get[String]("code") ~
      get[String]("resource") ~
      get[String]("action") ~
      get[Option[String]]("description")).map {
      case id ~ code ~ resource ~ action ~ desc => Permission(id, code, resource, action, desc)
    }

  private def loadRolePermissions(roleId: UUID)(using conn: Connection): Seq[String] =
    SQL"""
      SELECT p.code
      FROM role_permissions rp
      JOIN permissions p ON p.id = rp.permission_id
      WHERE rp.role_id = $roleId::uuid
      ORDER BY p.code
    """.as(scalar[String].*)

  private val roleBaseParser: RowParser[(UUID, String, String, Option[String], Boolean, Instant, Instant)] =
    get[UUID]("id") ~
      get[String]("code") ~
      get[String]("name") ~
      get[Option[String]]("description") ~
      get[Boolean]("is_system") ~
      get[Instant]("created_at") ~
      get[Instant]("updated_at") map {
      case id ~ code ~ name ~ desc ~ isSystem ~ created ~ updated =>
        (id, code, name, desc, isSystem, created, updated)
    }

  def listRoles(): Seq[Role] =
    db.withConnection { implicit conn =>
      val rows = SQL"""
        SELECT id, code, name, description, is_system, created_at, updated_at
        FROM roles
        ORDER BY is_system DESC, code ASC
      """.as(roleBaseParser.*)

      rows.map { case (id, code, name, desc, isSystem, created, updated) =>
        Role(id, code, name, desc, isSystem, loadRolePermissions(id), created, updated)
      }
    }

  def findRoleById(id: UUID): Option[Role] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT id, code, name, description, is_system, created_at, updated_at
        FROM roles
        WHERE id = $id::uuid
      """.as(roleBaseParser.singleOpt).map { case (rid, code, name, desc, isSystem, created, updated) =>
        Role(rid, code, name, desc, isSystem, loadRolePermissions(rid), created, updated)
      }
    }

  def findExistingRoleCodes(codes: Seq[String]): Set[String] =
    if codes.isEmpty then Set.empty
    else
      db.withConnection { implicit conn =>
        SQL"""
          SELECT code FROM roles WHERE code IN ($codes)
        """.as(scalar[String].*).toSet
      }

  def findExistingPermissionCodes(codes: Seq[String]): Set[String] =
    if codes.isEmpty then Set.empty
    else
      db.withConnection { implicit conn =>
        SQL"""
          SELECT code FROM permissions WHERE code IN ($codes)
        """.as(scalar[String].*).toSet
      }

  def listPermissions(): Seq[Permission] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT id, code, resource, action, description
        FROM permissions
        ORDER BY resource, action
      """.as(permParser.*)
    }

  def createRole(code: String, name: String, description: Option[String], permissionCodes: Seq[String]): Role =
    db.withTransaction { implicit conn =>
      val id = SQL"""
        INSERT INTO roles (code, name, description, is_system)
        VALUES ($code, $name, $description, FALSE)
        RETURNING id
      """.as(scalar[UUID].single)

      permissionCodes.distinct.foreach { permCode =>
        SQL"""
          INSERT INTO role_permissions (role_id, permission_id)
          SELECT $id::uuid, p.id FROM permissions p WHERE p.code = $permCode
          ON CONFLICT DO NOTHING
        """.executeUpdate()
      }

      val (rid, c, n, d, sys, cr, up) = SQL"""
        SELECT id, code, name, description, is_system, created_at, updated_at
        FROM roles WHERE id = $id::uuid
      """.as(roleBaseParser.single)
      Role(rid, c, n, d, sys, loadRolePermissions(rid), cr, up)
    }

  def updateRole(id: UUID, name: String, description: Option[String], permissionCodes: Seq[String]): (Role, Seq[UUID]) =
    db.withTransaction { implicit conn =>
      SQL"""
        UPDATE roles SET name = $name, description = $description WHERE id = $id::uuid
      """.executeUpdate()

      SQL"DELETE FROM role_permissions WHERE role_id = $id::uuid".executeUpdate()
      permissionCodes.distinct.foreach { permCode =>
        SQL"""
          INSERT INTO role_permissions (role_id, permission_id)
          SELECT $id::uuid, p.id FROM permissions p WHERE p.code = $permCode
          ON CONFLICT DO NOTHING
        """.executeUpdate()
      }

      val affectedUserIds = SQL"""
        SELECT user_id FROM user_roles WHERE role_id = $id::uuid
      """.as(scalar[UUID].*)

      val (rid, c, n, d, sys, cr, up) = SQL"""
        SELECT id, code, name, description, is_system, created_at, updated_at
        FROM roles WHERE id = $id::uuid
      """.as(roleBaseParser.single)
      (Role(rid, c, n, d, sys, loadRolePermissions(rid), cr, up), affectedUserIds)
    }
