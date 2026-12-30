package controllers

import cache.ValkeyCacheService
import config.DatabaseExecutionContext
import play.api.db.Database
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future
import scala.util.Try

@Singleton
class HealthController @Inject()(
  cc: ControllerComponents,
  db: Database,
  valkey: ValkeyCacheService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def live = Action {
    Ok(Json.obj("status" -> "UP"))
  }

  def ready = Action.async {
    Future {
      val dbOk = Try {
        db.withConnection { conn =>
          val st = conn.createStatement()
          try st.executeQuery("SELECT 1").next()
          finally st.close()
        }
      }.getOrElse(false)

      val valkeyOk = valkey.isHealthy
      val payload = Json.obj(
        "status" -> (if dbOk then "UP" else "DOWN"),
        "checks" -> Json.obj(
          "postgresql" -> (if dbOk then "UP" else "DOWN"),
          "valkey"     -> (if valkeyOk then "UP" else "DEGRADED")
        )
      )
      if dbOk then Ok(payload) else ServiceUnavailable(payload)
    }(dbEc)
  }
