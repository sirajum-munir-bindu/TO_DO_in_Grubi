package controllers

import auth.AuthAction
import config.DatabaseExecutionContext
import models.Permissions
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}
import services.DashboardService

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class DashboardController @Inject()(
  cc: ControllerComponents,
  authAction: AuthAction,
  dashboardService: DashboardService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  def superAdmin =
    (authAction andThen authAction.requirePermission(Permissions.DashboardSuperAdmin)).async { _ =>
      Future {
        Ok(Json.obj("data" -> dashboardService.superAdminDashboard()))
      }(dbEc)
    }

  def admin =
    (authAction andThen authAction.requirePermission(Permissions.DashboardAdmin)).async { _ =>
      Future {
        Ok(Json.obj("data" -> dashboardService.adminDashboard()))
      }(dbEc)
    }

  def manager =
    (authAction andThen authAction.requirePermission(Permissions.DashboardManager)).async { request =>
      Future {
        Ok(Json.obj("data" -> dashboardService.managerDashboard(request.principal.userId)))
      }(dbEc)
    }

  def employee =
    (authAction andThen authAction.requirePermission(Permissions.DashboardEmployee)).async { request =>
      Future {
        Ok(Json.obj("data" -> dashboardService.employeeDashboard(request.principal.userId)))
      }(dbEc)
    }
