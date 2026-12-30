package repositories

import anorm.*
import anorm.SqlParser.*
import models.SystemSetting
import play.api.db.Database

import java.time.Instant
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class SystemRepository @Inject()(db: Database):

  private val parser: RowParser[SystemSetting] =
    (get[String]("setting_key") ~
      get[String]("setting_value") ~
      get[Option[String]]("description") ~
      get[Option[UUID]]("updated_by") ~
      get[Instant]("updated_at")).map {
      case k ~ v ~ d ~ by ~ at => SystemSetting(k, v, d, by, at)
    }

  def listSettings(): Seq[SystemSetting] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT setting_key, setting_value, description, updated_by, updated_at
        FROM system_settings
        ORDER BY setting_key ASC
      """.as(parser.*)
    }

  def upsertSetting(key: String, value: String, updatedBy: UUID): SystemSetting =
    db.withConnection { implicit conn =>
      SQL"""
        INSERT INTO system_settings (setting_key, setting_value, updated_by, updated_at)
        VALUES ($key, $value, $updatedBy::uuid, NOW())
        ON CONFLICT (setting_key) DO UPDATE
        SET setting_value = EXCLUDED.setting_value,
            updated_by    = EXCLUDED.updated_by,
            updated_at    = NOW()
        RETURNING setting_key, setting_value, description, updated_by, updated_at
      """.as(parser.single)
    }
