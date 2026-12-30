package controllers

import auth.AuthAction
import config.{DatabaseExecutionContext, ValidationUtil}
import dtos.{ApiEnvelope, UpdateSystemSettingRequest}
import dtos.JsonFormats.given
import models.Permissions
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}
import repositories.{AuditRepository, SystemRepository}

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class SystemController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  auditRepo: AuditRepository,
  systemRepo: SystemRepository,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def auditLogs(page: Int, pageSize: Int, actorId: Option[String], entityType: Option[String], action: Option[String]) =
    (authAction andThen authAction.requirePermission(Permissions.AuditRead)).async { _ =>
      val (p, ps) = ValidationUtil.clampPagination(page, pageSize)
      val actorUuid = actorId.map(_.trim).filter(_.nonEmpty).map(s => ValidationUtil.parseUuid(s, "actorId"))
      Future {
        Ok(ApiEnvelope.paged(auditRepo.list(p, ps, actorUuid, entityType, action)))
      }(dbEc)
    }

  def listSettings =
    (authAction andThen authAction.requirePermission(Permissions.SystemSettings)).async { _ =>
      Future {
        Ok(ApiEnvelope.ok(systemRepo.listSettings()))
      }(dbEc)
    }

  def updateSetting =
    (authAction andThen authAction.requirePermission(Permissions.SystemSettings)).async(parse.json) { request =>
      val req = ValidationUtil.parseJson[UpdateSystemSettingRequest](request.body)
      val key = ValidationUtil.requireNonBlank(req.key, "key", 100)
      val value = req.value.trim.take(500)
      Future {
        val updated = systemRepo.upsertSetting(key, value, request.principal.userId)
        auditRepo.record(
          Some(request.principal.userId),
          "SYSTEM_SETTING_UPDATED",
          "system_setting",
          None,
          Json.obj("key" -> key, "value" -> value),
          Some(request.remoteAddress),
          request.headers.get("User-Agent")
        )
        Ok(ApiEnvelope.ok(updated))
      }(dbEc)
    }
