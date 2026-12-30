package config

import auth.PasswordHasher
import models.RoleCodes
import play.api.Logging
import play.api.db.evolutions.ApplicationEvolutions
import repositories.{AuditRepository, UserRepository}
import play.api.libs.json.Json

import javax.inject.{Inject, Singleton}
import scala.util.Try

@Singleton
class BootstrapSeeder @Inject()(
  evolutions: ApplicationEvolutions,
  appConfig: AppConfig,
  userRepo: UserRepository,
  auditRepo: AuditRepository,
  passwordHasher: PasswordHasher
) extends Logging:

  if appConfig.bootstrap.enabled then
    Try {
      val email = appConfig.bootstrap.email.trim.toLowerCase
      val pwd   = appConfig.bootstrap.password
      if email.nonEmpty && pwd.nonEmpty then
        userRepo.findByEmail(email) match
          case Some(_) =>
            logger.info(s"Bootstrap Super Admin already exists ($email)")
          case None =>
            val hash = passwordHasher.hash(pwd)
            val created = userRepo.createUser(
              email        = email,
              fullName     = appConfig.bootstrap.fullName.trim,
              passwordHash = hash,
              roleCodes    = Seq(RoleCodes.SuperAdmin),
              assignedBy   = None
            )
            auditRepo.record(
              actorId    = None,
              action     = "SYSTEM_BOOTSTRAP_ADMIN_CREATED",
              entityType = "user",
              entityId   = Some(created.id),
              metadata   = Json.obj("email" -> created.email)
            )
            logger.info(s"Created bootstrap Super Admin account ($email)")
    }.recover { case ex =>
      logger.warn(s"Bootstrap seeding skipped/failed: ${ex.getMessage}")
    }
