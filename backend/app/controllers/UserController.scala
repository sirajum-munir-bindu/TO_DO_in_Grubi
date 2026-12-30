package controllers

import auth.AuthAction
import config.{DatabaseExecutionContext, ValidationUtil}
import dtos.{ApiEnvelope, CreateUserRequest, UpdateUserRequest, UpdateUserRolesRequest}
import dtos.JsonFormats.given
import models.{Permissions, RoleCodes}
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}
import services.UserService

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class UserController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  userService: UserService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def list(page: Int, pageSize: Int, search: Option[String], role: Option[String], isActive: Option[Boolean]) =
    (authAction andThen authAction.requirePermission(Permissions.UsersReadAll)).async { request =>
      Future {
        Ok(ApiEnvelope.paged(userService.listUsers(request.principal, page, pageSize, search, role, isActive)))
      }(dbEc)
    }

  def assignableMembers =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsManageMembers)).async { _ =>
      Future {
        Ok(Json.obj("data" -> userService.listAssignableMembers()))
      }(dbEc)
    }

  def getById(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.UsersReadAll)).async { request =>
      val uuid = ValidationUtil.parseUuid(id, "userId")
      Future {
        Ok(ApiEnvelope.ok(userService.getUser(request.principal, uuid)))
      }(dbEc)
    }

  def create = authAction.async(parse.json) { request =>
    val p   = request.principal
    val req = ValidationUtil.parseJson[CreateUserRequest](request.body)
    val ip  = Some(request.remoteAddress)
    val ua  = request.headers.get("User-Agent")
    if !(p.hasPermission(Permissions.UsersCreateAdmin) ||
         p.hasPermission(Permissions.UsersCreateManager) ||
         p.hasPermission(Permissions.UsersCreateEmployee))
    then
      throw new errors.ForbiddenException("You do not have permission to create users")
    Future {
      Created(ApiEnvelope.ok(userService.createUser(p, req, ip, ua)))
    }(dbEc)
  }

  def update(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.UsersUpdate)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "userId")
      val req  = ValidationUtil.parseJson[UpdateUserRequest](request.body)
      val ip   = Some(request.remoteAddress)
      val ua   = request.headers.get("User-Agent")
      Future {
        Ok(ApiEnvelope.ok(userService.updateUser(request.principal, uuid, req, ip, ua)))
      }(dbEc)
    }

  def updateRoles(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.UsersUpdate)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "userId")
      val req  = ValidationUtil.parseJson[UpdateUserRolesRequest](request.body)
      val ip   = Some(request.remoteAddress)
      val ua   = request.headers.get("User-Agent")
      Future {
        Ok(ApiEnvelope.ok(userService.updateRoles(request.principal, uuid, req, ip, ua)))
      }(dbEc)
    }

  def deactivate(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.UsersDeactivate)).async { request =>
      val uuid = ValidationUtil.parseUuid(id, "userId")
      val ip   = Some(request.remoteAddress)
      val ua   = request.headers.get("User-Agent")
      Future {
        userService.deactivateUser(request.principal, uuid, ip, ua)
        Ok(Json.obj("data" -> Json.obj("deactivated" -> true, "userId" -> uuid.toString)))
      }(dbEc)
    }

  def deletePermanent(id: String) =
    (authAction andThen authAction.requireRole(RoleCodes.SuperAdmin)).async { request =>
      val uuid = ValidationUtil.parseUuid(id, "userId")
      val ip   = Some(request.remoteAddress)
      val ua   = request.headers.get("User-Agent")
      Future {
        userService.deleteUserPermanently(request.principal, uuid, ip, ua)
        Ok(Json.obj("data" -> Json.obj("deleted" -> true, "userId" -> uuid.toString)))
      }(dbEc)
    }
