package repositories

import anorm.*
import anorm.SqlParser.*
import models.{AuditLogEntry, PagedResult}
import play.api.db.Database
import play.api.libs.json.{JsObject, Json}

import java.sql.Connection
import java.time.Instant
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class AuditRepository @Inject()(db: Database):

  private val rowParser: RowParser[AuditLogEntry] =
    (get[UUID]("id") ~
      get[Option[UUID]]("actor_id") ~
      get[Option[String]]("actor_email") ~
      get[String]("action") ~
      get[String]("entity_type") ~
      get[Option[UUID]]("entity_id") ~
      get[String]("metadata_text") ~
      get[Option[String]]("ip_address") ~
      get[Option[String]]("user_agent") ~
      get[Instant]("created_at")).map {
      case id ~ actorId ~ actorEmail ~ action ~ entityType ~ entityId ~ meta ~ ip ~ ua ~ createdAt =>
        AuditLogEntry(id, actorId, actorEmail, action, entityType, entityId, meta, ip, ua, createdAt)
    }

  def recordInTx(
    actorId: Option[UUID],
    action: String,
    entityType: String,
    entityId: Option[UUID],
    metadata: JsObject = Json.obj(),
    ipAddress: Option[String] = None,
    userAgent: Option[String] = None
  )(using conn: Connection): Unit =
    SQL"""
      INSERT INTO audit_logs (actor_id, action, entity_type, entity_id, metadata, ip_address, user_agent)
      VALUES ($actorId::uuid, $action, $entityType, $entityId::uuid, ${Json.stringify(metadata)}::jsonb, $ipAddress, $userAgent)
    """.executeUpdate()

  def record(
    actorId: Option[UUID],
    action: String,
    entityType: String,
    entityId: Option[UUID],
    metadata: JsObject = Json.obj(),
    ipAddress: Option[String] = None,
    userAgent: Option[String] = None
  ): Unit =
    db.withConnection { implicit conn =>
      recordInTx(actorId, action, entityType, entityId, metadata, ipAddress, userAgent)
    }

  def list(
    page: Int,
    pageSize: Int,
    actorId: Option[UUID],
    entityType: Option[String],
    action: Option[String]
  ): PagedResult[AuditLogEntry] =
    db.withConnection { implicit conn =>
      val whereClauses = scala.collection.mutable.ListBuffer[String]("1=1")
      val params       = scala.collection.mutable.ListBuffer[NamedParameter]()

      actorId.foreach { a =>
        whereClauses += "al.actor_id = {actorId}::uuid"
        params += ("actorId" -> a.toString)
      }
      entityType.map(_.trim).filter(_.nonEmpty).foreach { e =>
        whereClauses += "al.entity_type = {entityType}"
        params += ("entityType" -> e)
      }
      action.map(_.trim).filter(_.nonEmpty).foreach { act =>
        whereClauses += "al.action ILIKE {actionPattern}"
        params += ("actionPattern" -> s"%$act%")
      }

      val whereSql = whereClauses.mkString(" AND ")
      val offset   = (page - 1) * pageSize

      val total = SQL(s"SELECT COUNT(*) FROM audit_logs al WHERE $whereSql")
        .on(params.toSeq*)
        .as(scalar[Long].single)

      val pagedParams: Seq[NamedParameter] = params.toSeq ++ Seq[NamedParameter]("limit" -> pageSize, "offset" -> offset)
      val items = SQL(
        s"""
           |SELECT al.id, al.actor_id, u.email AS actor_email, al.action, al.entity_type,
           |       al.entity_id, al.metadata::text AS metadata_text, al.ip_address,
           |       al.user_agent, al.created_at
           |FROM audit_logs al
           |LEFT JOIN users u ON u.id = al.actor_id
           |WHERE $whereSql
           |ORDER BY al.created_at DESC
           |LIMIT {limit} OFFSET {offset}
           |""".stripMargin
      )
        .on(pagedParams*)
        .as(rowParser.*)

      PagedResult(items, page, pageSize, total)
    }
