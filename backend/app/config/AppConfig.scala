package config

import play.api.Configuration
import javax.inject.{Inject, Singleton}
import scala.concurrent.duration.*

@Singleton
class AppConfig @Inject()(config: Configuration):
  val env: String            = config.getOptional[String]("app.env").getOrElse("development")
  val enableApiDocs: Boolean = config.getOptional[Boolean]("app.enableApiDocs").getOrElse(true)

  object auth:
    val jwtSecret: String            = config.get[String]("app.auth.jwtSecret")
    val jwtIssuer: String            = config.get[String]("app.auth.jwtIssuer")
    val jwtAudience: String          = config.get[String]("app.auth.jwtAudience")
    val accessTokenTtl: Duration     = config.get[Int]("app.auth.accessTokenTtlMinutes").minutes
    val refreshTokenTtlDays: Int     = config.get[Int]("app.auth.refreshTokenTtlDays")
    val cookieSecure: Boolean        = config.getOptional[Boolean]("app.auth.cookieSecure").getOrElse(false)
    val rateLimitPerMinute: Int      = config.getOptional[Int]("app.auth.rateLimitPerMinute").getOrElse(15)
    val argon2Iterations: Int        = config.get[Int]("app.auth.argon2.iterations")
    val argon2MemoryKb: Int          = config.get[Int]("app.auth.argon2.memoryKb")
    val argon2Parallelism: Int       = config.get[Int]("app.auth.argon2.parallelism")

  object valkey:
    val enabled: Boolean       = config.getOptional[Boolean]("app.valkey.enabled").getOrElse(true)
    val uri: String            = config.getOptional[String]("app.valkey.uri").getOrElse("redis://localhost:6379/0")
    val commandTimeoutMs: Long = config.getOptional[Long]("app.valkey.commandTimeoutMs").getOrElse(150L)

  object bootstrap:
    val enabled: Boolean = config.getOptional[Boolean]("app.bootstrap.enabled").getOrElse(false)
    val email: String    = config.getOptional[String]("app.bootstrap.email").getOrElse("superadmin@company.local")
    val fullName: String = config.getOptional[String]("app.bootstrap.fullName").getOrElse("System Super Admin")
    val password: String = config.getOptional[String]("app.bootstrap.password").getOrElse("")
