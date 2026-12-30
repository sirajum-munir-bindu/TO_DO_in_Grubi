package controllers

import auth.AuthAction
import config.{DatabaseExecutionContext, ValidationUtil}
import dtos.{ApiEnvelope, CreateTaskRequest, UpdateTaskRequest, UpdateTaskStatusRequest}
import dtos.JsonFormats.given
import models.Permissions
import play.api.mvc.{AbstractController, ControllerComponents}
import services.TaskService

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class TaskController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  taskService: TaskService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def listByProject(
    id: String,
    status: Option[String],
    priority: Option[String],
    assigneeId: Option[String],
    search: Option[String]
  ) = authAction.async { request =>
    val pid = ValidationUtil.parseUuid(id, "projectId")
    Future {
      Ok(ApiEnvelope.ok(taskService.listProjectTasks(request.principal, pid, status, priority, assigneeId, search)))
    }(dbEc)
  }

  def create(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.TasksCreate)).async(parse.json) { request =>
      val pid = ValidationUtil.parseUuid(id, "projectId")
      val req = ValidationUtil.parseJson[CreateTaskRequest](request.body)
      Future {
        Created(ApiEnvelope.ok(taskService.createTask(request.principal, pid, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def getById(id: String) = authAction.async { request =>
    val tid = ValidationUtil.parseUuid(id, "taskId")
    Future {
      Ok(ApiEnvelope.ok(taskService.getTask(request.principal, tid)))
    }(dbEc)
  }

  def update(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.TasksUpdate)).async(parse.json) { request =>
      val tid = ValidationUtil.parseUuid(id, "taskId")
      val req = ValidationUtil.parseJson[UpdateTaskRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(taskService.updateTask(request.principal, tid, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def updateStatus(id: String) =
    (authAction andThen authAction.requirePermission(Permissions.TasksUpdateStatus)).async(parse.json) { request =>
      val tid = ValidationUtil.parseUuid(id, "taskId")
      val req = ValidationUtil.parseJson[UpdateTaskStatusRequest](request.body)
      Future {
        Ok(ApiEnvelope.ok(taskService.updateTaskStatus(request.principal, tid, req, Some(request.remoteAddress), request.headers.get("User-Agent"))))
      }(dbEc)
    }

  def history(id: String) = authAction.async { request =>
    val tid = ValidationUtil.parseUuid(id, "taskId")
    Future {
      Ok(ApiEnvelope.ok(taskService.getHistory(request.principal, tid)))
    }(dbEc)
  }
