package controllers

import auth.AuthAction
import config.{DatabaseExecutionContext, ValidationUtil}
import dtos.{ApiEnvelope, CreateRoleRequest, UpdateRoleRequest}
import dtos.JsonFormats.given
import models.Permissions
import play.api.mvc.{AbstractController, ControllerComponents}
import services.RoleService

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class RoleController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  roleService: RoleService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def list =
    (authAction andThen authAction.requirePermission(Permissions.RolesRead)).async { _ =>
      Future {
        Ok(ApiEnvelope.ok(roleService.listRoles()))
      }(dbEc)
    }

  def listPermissions =
    (authAction andThen authAction.requirePermission(Permissions.RolesRead)).async { _ =>
      Future {
        Ok(ApiEnvelope.ok(roleService.listPermissions()))
      }(dbEc)
    }

  def create =
    (authAction andThen authAction.requirePermission(Permissions.RolesManage)).async(parse.json) { request =>
      val req = ValidationUtil.parseJson[CreateRoleRequest](request.body)
      Future {
        Created(ApiEnvelope.ok(roleService.createRole(request.principal, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def update(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.RolesManage)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "roleId")
      val req  = ValidationUtil.parseJson[UpdateRoleRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(roleService.updateRole(request.principal, uuid, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }
