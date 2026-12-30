package controllers

import auth.AuthAction
import config.{DatabaseExecutionContext, ValidationUtil}
import dtos.{AddProjectMemberRequest, ApiEnvelope, AssignManagerRequest, CreateProjectRequest, RejectProjectRequest, UpdateProjectRequest}
import dtos.JsonFormats.given
import models.{Permissions, RoleCodes}
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}
import services.ProjectService

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class ProjectController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  projectService: ProjectService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def list(page: Int, pageSize: Int, search: Option[String], status: Option[String], approvalStatus: Option[String]) =
    authAction.async { request =>
      Future {
        Ok(ApiEnvelope.paged(projectService.listProjects(request.principal, page, pageSize, search, status, approvalStatus)))
      }(dbEc)
    }

  def getById(id: String) = authAction.async { request =>
    val uuid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      Ok(ApiEnvelope.ok(projectService.getProject(request.principal, uuid)))
    }(dbEc)
  }

  def create =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsCreate)).async(parse.json) { request =>
      val req = ValidationUtil.parseJson[CreateProjectRequest](request.body)
      Future {
        Created(ApiEnvelope.ok(projectService.createProject(request.principal, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def update(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsUpdate)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "projectId")
      val req  = ValidationUtil.parseJson[UpdateProjectRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(projectService.updateProject(request.principal, uuid, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def assignManager(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsAssignManager)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "projectId")
      val req  = ValidationUtil.parseJson[AssignManagerRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(projectService.assignManager(request.principal, uuid, req.managerId, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def listMembers(id: String) = authAction.async { request =>
    val uuid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      Ok(ApiEnvelope.ok(projectService.listMembers(request.principal, uuid)))
    }(dbEc)
  }

  def addMember(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsManageMembers)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "projectId")
      val req  = ValidationUtil.parseJson[AddProjectMemberRequest](request.body)
      Future {
        Created(ApiEnvelope.ok(projectService.addMember(request.principal, uuid, req.userId, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def removeMember(id: String, userId: String) =
    (authAction andThen authAction.requirePermission(Permissions.ProjectsManageMembers)).async { request =>
      val pid = ValidationUtil.parseUuid(id, "projectId")
      val uid = ValidationUtil.parseUuid(userId, "userId")
      Future {
        projectService.removeMember(request.principal, pid, uid, Some(request.remoteAddress), request.headers.get("User-Agent"))
        Ok(Json.obj("data" -> Json.obj("removed" -> true, "projectId" -> pid.toString, "userId" -> uid.toString)))
      }(dbEc)
    }

  def progress(id: String) = authAction.async { request =>
    val uuid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      Ok(Json.obj("data" -> projectService.getProgress(request.principal, uuid)))
    }(dbEc)
  }

  def memberStats(id: String) = authAction.async { request =>
    val uuid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      Ok(Json.obj("data" -> projectService.getMemberStats(request.principal, uuid)))
    }(dbEc)
  }

  def approve(id: String) =
    (authAction andThen authAction.requireRole(RoleCodes.Admin)).async { request =>
      val uuid = ValidationUtil.parseUuid(id, "projectId")
      Future {
        Ok(ApiEnvelope.ok(projectService.approveProject(request.principal, uuid, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def reject(id: String) =
    (authAction andThen authAction.requireRole(RoleCodes.Admin)).async(parse.json) { request =>
      val uuid = ValidationUtil.parseUuid(id, "projectId")
      val req  = ValidationUtil.parseJson[RejectProjectRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(projectService.rejectProject(request.principal, uuid, req.reason, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def delete(id: String) = authAction.async { request =>
    val uuid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      projectService.deleteProject(request.principal, uuid, Some(request.remoteAddress), request.headers.get("User-Agent"))
      Ok(Json.obj("data" -> Json.obj("deleted" -> true, "projectId" -> uuid.toString)))
    }(dbEc)
  }
