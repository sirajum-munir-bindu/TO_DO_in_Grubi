package cache

import config.AppConfig
import io.lettuce.core.api.StatefulRedisConnection
import io.lettuce.core.{ClientOptions, RedisClient, RedisURI, SetArgs, TimeoutOptions}
import play.api.Logging
import play.api.inject.ApplicationLifecycle
import play.api.libs.json.{Json, Reads, Writes}

import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.{Inject, Singleton}
import scala.concurrent.Future
import scala.util.Try

object CacheKeys:
  def userPermissions(userId: UUID): String   = s"perm:user:$userId"
  def revokedJti(jti: String): String         = s"token:revoked:$jti"
  def projectSummary(projectId: UUID): String = s"proj:summary:$projectId"
  def projectMembers(projectId: UUID): String = s"proj:members:$projectId"
  def dashboardSuperAdmin: String             = "dash:super_admin"
  def dashboardAdmin: String                  = "dash:admin"
  def dashboardManager(userId: UUID): String  = s"dash:manager:$userId"
  def dashboardEmployee(userId: UUID): String = s"dash:employee:$userId"
  def authRateLimit(ip: String, min: Long): String = s"ratelimit:auth:$ip:$min"

@Singleton
class ValkeyCacheService @Inject()(
  appConfig: AppConfig,
  lifecycle: ApplicationLifecycle
) extends Logging:

  private val enabled = appConfig.valkey.enabled
  private val timeoutMs = appConfig.valkey.commandTimeoutMs

  @volatile private var clientOpt: Option[RedisClient] = None
  @volatile private var connOpt: Option[StatefulRedisConnection[String, String]] = None

  if enabled then
    Try {
      val uri = RedisURI.create(appConfig.valkey.uri)
      uri.setTimeout(Duration.ofMillis(timeoutMs))
      val client = RedisClient.create(uri)
      client.setOptions(
        ClientOptions.builder()
          .timeoutOptions(TimeoutOptions.enabled(Duration.ofMillis(timeoutMs)))
          .autoReconnect(true)
          .build()
      )
      clientOpt = Some(client)
      val conn = client.connect()
      conn.sync().ping()
      connOpt = Some(conn)
      logger.info("Connected to Valkey cache successfully")
    }.recover { case ex =>
      logger.warn(s"Valkey unavailable at startup (${ex.getMessage}). Continuing with graceful PostgreSQL fallback.")
    }

  lifecycle.addStopHook { () =>
    Future.successful {
      connOpt.foreach(c => Try(c.close()))
      clientOpt.foreach(c => Try(c.shutdown(0, 500, TimeUnit.MILLISECONDS)))
      connOpt = None
      clientOpt = None
    }
  }

  private def connection: Option[StatefulRedisConnection[String, String]] =
    if !enabled then None
    else
      connOpt match
        case some @ Some(c) if c.isOpen => some
        case _ =>
          clientOpt.flatMap { client =>
            Try {
              val c = client.connect()
              connOpt = Some(c)
              c
            }.toOption
          }

  def isHealthy: Boolean =
    connection.exists(c => Try(c.sync().ping() == "PONG").getOrElse(false))

  def getRaw(key: String): Option[String] =
    connection.flatMap { c =>
      Try(Option(c.sync().get(key))).recover { case ex =>
        logger.warn(s"Valkey GET failed for key=$key: ${ex.getMessage}")
        None
      }.getOrElse(None)
    }

  def setRaw(key: String, value: String, ttlSeconds: Long): Unit =
    if ttlSeconds > 0 then
      connection.foreach { c =>
        Try(c.sync().set(key, value, SetArgs.Builder.ex(ttlSeconds))).recover { case ex =>
          logger.warn(s"Valkey SET failed for key=$key: ${ex.getMessage}")
        }
      }

  def getJson[T: Reads](key: String): Option[T] =
    getRaw(key).flatMap { raw =>
      Try(Json.parse(raw).validate[T].asOpt).getOrElse(None)
    }

  def setJson[T: Writes](key: String, value: T, ttlSeconds: Long): Unit =
    setRaw(key, Json.stringify(Json.toJson(value)), ttlSeconds)

  def delete(keys: String*): Unit =
    if keys.nonEmpty then
      connection.foreach { c =>
        Try(c.sync().del(keys*)).recover { case ex =>
          logger.warn(s"Valkey DEL failed for keys=${keys.mkString(",")}: ${ex.getMessage}")
        }
      }

  def incrementWithExpiry(key: String, ttlSeconds: Long): Option[Long] =
    connection.flatMap { c =>
      Try {
        val count = c.sync().incr(key).toLong
        if count == 1L then c.sync().expire(key, ttlSeconds)
        Some(count)
      }.recover { case ex =>
        logger.warn(s"Valkey INCR failed for key=$key: ${ex.getMessage}")
        None
      }.getOrElse(None)
    }

  def invalidateProject(projectId: UUID, managerId: Option[UUID], affectedUserIds: Seq[UUID] = Seq.empty): Unit =
    val baseKeys = Seq(
      CacheKeys.projectSummary(projectId),
      CacheKeys.projectMembers(projectId),
      CacheKeys.dashboardSuperAdmin,
      CacheKeys.dashboardAdmin
    )
    val mgrKeys = managerId.map(CacheKeys.dashboardManager).toSeq
    val empKeys = affectedUserIds.distinct.map(CacheKeys.dashboardEmployee)
    delete((baseKeys ++ mgrKeys ++ empKeys)*)

  def invalidateUserAuth(userId: UUID): Unit =
    delete(
      CacheKeys.userPermissions(userId),
      CacheKeys.dashboardSuperAdmin,
      CacheKeys.dashboardAdmin,
      CacheKeys.dashboardManager(userId),
      CacheKeys.dashboardEmployee(userId)
    )

  def invalidateGlobalDashboards(): Unit =
    delete(CacheKeys.dashboardSuperAdmin, CacheKeys.dashboardAdmin)
