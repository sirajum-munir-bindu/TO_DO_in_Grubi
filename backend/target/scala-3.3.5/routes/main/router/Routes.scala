// @GENERATOR:play-routes-compiler
// @SOURCE:conf/routes

package router

import play.core.routing._
import play.core.routing.HandlerInvokerFactory._

import play.api.mvc._

import _root_.controllers.Assets.Asset

class Routes(
  override val errorHandler: play.api.http.HttpErrorHandler, 
  // @LINE:5
  HealthController_6: controllers.HealthController,
  // @LINE:7
  DocsController_7: controllers.DocsController,
  // @LINE:11
  AuthController_3: controllers.AuthController,
  // @LINE:17
  UserController_5: controllers.UserController,
  // @LINE:27
  RoleController_4: controllers.RoleController,
  // @LINE:33
  ProjectController_2: controllers.ProjectController,
  // @LINE:48
  TaskController_8: controllers.TaskController,
  // @LINE:56
  DashboardController_0: controllers.DashboardController,
  // @LINE:62
  SystemController_1: controllers.SystemController,
  val prefix: String
) extends GeneratedRouter {

  @javax.inject.Inject()
  def this(errorHandler: play.api.http.HttpErrorHandler,
    // @LINE:5
    HealthController_6: controllers.HealthController,
    // @LINE:7
    DocsController_7: controllers.DocsController,
    // @LINE:11
    AuthController_3: controllers.AuthController,
    // @LINE:17
    UserController_5: controllers.UserController,
    // @LINE:27
    RoleController_4: controllers.RoleController,
    // @LINE:33
    ProjectController_2: controllers.ProjectController,
    // @LINE:48
    TaskController_8: controllers.TaskController,
    // @LINE:56
    DashboardController_0: controllers.DashboardController,
    // @LINE:62
    SystemController_1: controllers.SystemController
  ) = this(errorHandler, HealthController_6, DocsController_7, AuthController_3, UserController_5, RoleController_4, ProjectController_2, TaskController_8, DashboardController_0, SystemController_1, "/")

  def withPrefix(addPrefix: String): Routes = {
    val prefix = play.api.routing.Router.concatPrefix(addPrefix, this.prefix)
    router.RoutesPrefix.setPrefix(prefix)
    new Routes(errorHandler, HealthController_6, DocsController_7, AuthController_3, UserController_5, RoleController_4, ProjectController_2, TaskController_8, DashboardController_0, SystemController_1, prefix)
  }

  private val defaultPrefix: String = {
    if (this.prefix.endsWith("/")) "" else "/"
  }

  def documentation = List(
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """health/live""", """controllers.HealthController.live"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """health/ready""", """controllers.HealthController.ready"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/openapi.yaml""", """controllers.DocsController.openApiSpec"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/docs""", """controllers.DocsController.swaggerUi"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/auth/login""", """controllers.AuthController.login"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/auth/refresh""", """controllers.AuthController.refresh"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/auth/logout""", """controllers.AuthController.logout"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/auth/me""", """controllers.AuthController.me"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/assignable-members""", """controllers.UserController.assignableMembers"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users""", """controllers.UserController.list(page:Int ?= 1, pageSize:Int ?= 20, search:Option[String], role:Option[String], isActive:Option[Boolean])"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users""", """controllers.UserController.create"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/""" + "$" + """id<[^/]+>""", """controllers.UserController.getById(id:String)"""),
    ("""PUT""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/""" + "$" + """id<[^/]+>""", """controllers.UserController.update(id:String)"""),
    ("""PATCH""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/""" + "$" + """id<[^/]+>/roles""", """controllers.UserController.updateRoles(id:String)"""),
    ("""DELETE""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/""" + "$" + """id<[^/]+>/permanent""", """controllers.UserController.deletePermanent(id:String)"""),
    ("""DELETE""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/users/""" + "$" + """id<[^/]+>""", """controllers.UserController.deactivate(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/roles""", """controllers.RoleController.list"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/roles""", """controllers.RoleController.create"""),
    ("""PUT""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/roles/""" + "$" + """id<[^/]+>""", """controllers.RoleController.update(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/permissions""", """controllers.RoleController.listPermissions"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects""", """controllers.ProjectController.list(page:Int ?= 1, pageSize:Int ?= 20, search:Option[String], status:Option[String], approvalStatus:Option[String])"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects""", """controllers.ProjectController.create"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>""", """controllers.ProjectController.getById(id:String)"""),
    ("""PUT""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>""", """controllers.ProjectController.update(id:String)"""),
    ("""DELETE""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>""", """controllers.ProjectController.delete(id:String)"""),
    ("""PATCH""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/manager""", """controllers.ProjectController.assignManager(id:String)"""),
    ("""PATCH""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/approve""", """controllers.ProjectController.approve(id:String)"""),
    ("""PATCH""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/reject""", """controllers.ProjectController.reject(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/members""", """controllers.ProjectController.listMembers(id:String)"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/members""", """controllers.ProjectController.addMember(id:String)"""),
    ("""DELETE""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/members/""" + "$" + """userId<[^/]+>""", """controllers.ProjectController.removeMember(id:String, userId:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/progress""", """controllers.ProjectController.progress(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/member-stats""", """controllers.ProjectController.memberStats(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/tasks""", """controllers.TaskController.listByProject(id:String, status:Option[String], priority:Option[String], assigneeId:Option[String], search:Option[String])"""),
    ("""POST""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/projects/""" + "$" + """id<[^/]+>/tasks""", """controllers.TaskController.create(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/tasks/""" + "$" + """id<[^/]+>""", """controllers.TaskController.getById(id:String)"""),
    ("""PUT""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/tasks/""" + "$" + """id<[^/]+>""", """controllers.TaskController.update(id:String)"""),
    ("""PATCH""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/tasks/""" + "$" + """id<[^/]+>/status""", """controllers.TaskController.updateStatus(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/tasks/""" + "$" + """id<[^/]+>/history""", """controllers.TaskController.history(id:String)"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/dashboard/super-admin""", """controllers.DashboardController.superAdmin"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/dashboard/admin""", """controllers.DashboardController.admin"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/dashboard/manager""", """controllers.DashboardController.manager"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/dashboard/employee""", """controllers.DashboardController.employee"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/audit-logs""", """controllers.SystemController.auditLogs(page:Int ?= 1, pageSize:Int ?= 25, actorId:Option[String], entityType:Option[String], action:Option[String])"""),
    ("""GET""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/system/settings""", """controllers.SystemController.listSettings"""),
    ("""PUT""", this.prefix + (if(this.prefix.endsWith("/")) "" else "/") + """api/system/settings""", """controllers.SystemController.updateSetting"""),
    Nil
  ).foldLeft(Seq.empty[(String, String, String)]) { (s,e) => e.asInstanceOf[Any] match {
    case r @ (_,_,_) => s :+ r.asInstanceOf[(String, String, String)]
    case l => s ++ l.asInstanceOf[List[(String, String, String)]]
  }}


  // @LINE:5
  private lazy val controllers_HealthController_live0_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("health/live")))
  )
  private lazy val controllers_HealthController_live0_invoker = createInvoker(
    HealthController_6.live,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.HealthController",
      "live",
      Nil,
      "GET",
      this.prefix + """health/live""",
      """ Health & OpenAPI Docs""",
      Seq()
    )
  )

  // @LINE:6
  private lazy val controllers_HealthController_ready1_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("health/ready")))
  )
  private lazy val controllers_HealthController_ready1_invoker = createInvoker(
    HealthController_6.ready,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.HealthController",
      "ready",
      Nil,
      "GET",
      this.prefix + """health/ready""",
      """""",
      Seq()
    )
  )

  // @LINE:7
  private lazy val controllers_DocsController_openApiSpec2_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/openapi.yaml")))
  )
  private lazy val controllers_DocsController_openApiSpec2_invoker = createInvoker(
    DocsController_7.openApiSpec,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DocsController",
      "openApiSpec",
      Nil,
      "GET",
      this.prefix + """api/openapi.yaml""",
      """""",
      Seq()
    )
  )

  // @LINE:8
  private lazy val controllers_DocsController_swaggerUi3_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/docs")))
  )
  private lazy val controllers_DocsController_swaggerUi3_invoker = createInvoker(
    DocsController_7.swaggerUi,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DocsController",
      "swaggerUi",
      Nil,
      "GET",
      this.prefix + """api/docs""",
      """""",
      Seq()
    )
  )

  // @LINE:11
  private lazy val controllers_AuthController_login4_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/auth/login")))
  )
  private lazy val controllers_AuthController_login4_invoker = createInvoker(
    AuthController_3.login,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.AuthController",
      "login",
      Nil,
      "POST",
      this.prefix + """api/auth/login""",
      """ Authentication""",
      Seq()
    )
  )

  // @LINE:12
  private lazy val controllers_AuthController_refresh5_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/auth/refresh")))
  )
  private lazy val controllers_AuthController_refresh5_invoker = createInvoker(
    AuthController_3.refresh,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.AuthController",
      "refresh",
      Nil,
      "POST",
      this.prefix + """api/auth/refresh""",
      """""",
      Seq()
    )
  )

  // @LINE:13
  private lazy val controllers_AuthController_logout6_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/auth/logout")))
  )
  private lazy val controllers_AuthController_logout6_invoker = createInvoker(
    AuthController_3.logout,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.AuthController",
      "logout",
      Nil,
      "POST",
      this.prefix + """api/auth/logout""",
      """""",
      Seq()
    )
  )

  // @LINE:14
  private lazy val controllers_AuthController_me7_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/auth/me")))
  )
  private lazy val controllers_AuthController_me7_invoker = createInvoker(
    AuthController_3.me,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.AuthController",
      "me",
      Nil,
      "GET",
      this.prefix + """api/auth/me""",
      """""",
      Seq()
    )
  )

  // @LINE:17
  private lazy val controllers_UserController_assignableMembers8_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/assignable-members")))
  )
  private lazy val controllers_UserController_assignableMembers8_invoker = createInvoker(
    UserController_5.assignableMembers,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "assignableMembers",
      Nil,
      "GET",
      this.prefix + """api/users/assignable-members""",
      """ Users""",
      Seq()
    )
  )

  // @LINE:18
  private lazy val controllers_UserController_list9_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users")))
  )
  private lazy val controllers_UserController_list9_invoker = createInvoker(
    UserController_5.list(fakeValue[Int], fakeValue[Int], fakeValue[Option[String]], fakeValue[Option[String]], fakeValue[Option[Boolean]]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "list",
      Seq(classOf[Int], classOf[Int], classOf[Option[String]], classOf[Option[String]], classOf[Option[Boolean]]),
      "GET",
      this.prefix + """api/users""",
      """""",
      Seq()
    )
  )

  // @LINE:19
  private lazy val controllers_UserController_create10_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users")))
  )
  private lazy val controllers_UserController_create10_invoker = createInvoker(
    UserController_5.create,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "create",
      Nil,
      "POST",
      this.prefix + """api/users""",
      """""",
      Seq()
    )
  )

  // @LINE:20
  private lazy val controllers_UserController_getById11_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_UserController_getById11_invoker = createInvoker(
    UserController_5.getById(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "getById",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/users/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:21
  private lazy val controllers_UserController_update12_route = Route("PUT",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_UserController_update12_invoker = createInvoker(
    UserController_5.update(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "update",
      Seq(classOf[String]),
      "PUT",
      this.prefix + """api/users/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:22
  private lazy val controllers_UserController_updateRoles13_route = Route("PATCH",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/roles")))
  )
  private lazy val controllers_UserController_updateRoles13_invoker = createInvoker(
    UserController_5.updateRoles(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "updateRoles",
      Seq(classOf[String]),
      "PATCH",
      this.prefix + """api/users/""" + "$" + """id<[^/]+>/roles""",
      """""",
      Seq()
    )
  )

  // @LINE:23
  private lazy val controllers_UserController_deletePermanent14_route = Route("DELETE",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/permanent")))
  )
  private lazy val controllers_UserController_deletePermanent14_invoker = createInvoker(
    UserController_5.deletePermanent(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "deletePermanent",
      Seq(classOf[String]),
      "DELETE",
      this.prefix + """api/users/""" + "$" + """id<[^/]+>/permanent""",
      """""",
      Seq()
    )
  )

  // @LINE:24
  private lazy val controllers_UserController_deactivate15_route = Route("DELETE",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/users/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_UserController_deactivate15_invoker = createInvoker(
    UserController_5.deactivate(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.UserController",
      "deactivate",
      Seq(classOf[String]),
      "DELETE",
      this.prefix + """api/users/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:27
  private lazy val controllers_RoleController_list16_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/roles")))
  )
  private lazy val controllers_RoleController_list16_invoker = createInvoker(
    RoleController_4.list,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.RoleController",
      "list",
      Nil,
      "GET",
      this.prefix + """api/roles""",
      """ Roles & Permissions""",
      Seq()
    )
  )

  // @LINE:28
  private lazy val controllers_RoleController_create17_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/roles")))
  )
  private lazy val controllers_RoleController_create17_invoker = createInvoker(
    RoleController_4.create,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.RoleController",
      "create",
      Nil,
      "POST",
      this.prefix + """api/roles""",
      """""",
      Seq()
    )
  )

  // @LINE:29
  private lazy val controllers_RoleController_update18_route = Route("PUT",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/roles/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_RoleController_update18_invoker = createInvoker(
    RoleController_4.update(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.RoleController",
      "update",
      Seq(classOf[String]),
      "PUT",
      this.prefix + """api/roles/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:30
  private lazy val controllers_RoleController_listPermissions19_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/permissions")))
  )
  private lazy val controllers_RoleController_listPermissions19_invoker = createInvoker(
    RoleController_4.listPermissions,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.RoleController",
      "listPermissions",
      Nil,
      "GET",
      this.prefix + """api/permissions""",
      """""",
      Seq()
    )
  )

  // @LINE:33
  private lazy val controllers_ProjectController_list20_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects")))
  )
  private lazy val controllers_ProjectController_list20_invoker = createInvoker(
    ProjectController_2.list(fakeValue[Int], fakeValue[Int], fakeValue[Option[String]], fakeValue[Option[String]], fakeValue[Option[String]]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "list",
      Seq(classOf[Int], classOf[Int], classOf[Option[String]], classOf[Option[String]], classOf[Option[String]]),
      "GET",
      this.prefix + """api/projects""",
      """ Projects""",
      Seq()
    )
  )

  // @LINE:34
  private lazy val controllers_ProjectController_create21_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects")))
  )
  private lazy val controllers_ProjectController_create21_invoker = createInvoker(
    ProjectController_2.create,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "create",
      Nil,
      "POST",
      this.prefix + """api/projects""",
      """""",
      Seq()
    )
  )

  // @LINE:35
  private lazy val controllers_ProjectController_getById22_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_ProjectController_getById22_invoker = createInvoker(
    ProjectController_2.getById(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "getById",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:36
  private lazy val controllers_ProjectController_update23_route = Route("PUT",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_ProjectController_update23_invoker = createInvoker(
    ProjectController_2.update(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "update",
      Seq(classOf[String]),
      "PUT",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:37
  private lazy val controllers_ProjectController_delete24_route = Route("DELETE",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_ProjectController_delete24_invoker = createInvoker(
    ProjectController_2.delete(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "delete",
      Seq(classOf[String]),
      "DELETE",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:38
  private lazy val controllers_ProjectController_assignManager25_route = Route("PATCH",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/manager")))
  )
  private lazy val controllers_ProjectController_assignManager25_invoker = createInvoker(
    ProjectController_2.assignManager(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "assignManager",
      Seq(classOf[String]),
      "PATCH",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/manager""",
      """""",
      Seq()
    )
  )

  // @LINE:39
  private lazy val controllers_ProjectController_approve26_route = Route("PATCH",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/approve")))
  )
  private lazy val controllers_ProjectController_approve26_invoker = createInvoker(
    ProjectController_2.approve(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "approve",
      Seq(classOf[String]),
      "PATCH",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/approve""",
      """""",
      Seq()
    )
  )

  // @LINE:40
  private lazy val controllers_ProjectController_reject27_route = Route("PATCH",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/reject")))
  )
  private lazy val controllers_ProjectController_reject27_invoker = createInvoker(
    ProjectController_2.reject(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "reject",
      Seq(classOf[String]),
      "PATCH",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/reject""",
      """""",
      Seq()
    )
  )

  // @LINE:41
  private lazy val controllers_ProjectController_listMembers28_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/members")))
  )
  private lazy val controllers_ProjectController_listMembers28_invoker = createInvoker(
    ProjectController_2.listMembers(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "listMembers",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/members""",
      """""",
      Seq()
    )
  )

  // @LINE:42
  private lazy val controllers_ProjectController_addMember29_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/members")))
  )
  private lazy val controllers_ProjectController_addMember29_invoker = createInvoker(
    ProjectController_2.addMember(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "addMember",
      Seq(classOf[String]),
      "POST",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/members""",
      """""",
      Seq()
    )
  )

  // @LINE:43
  private lazy val controllers_ProjectController_removeMember30_route = Route("DELETE",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/members/"), DynamicPart("userId", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_ProjectController_removeMember30_invoker = createInvoker(
    ProjectController_2.removeMember(fakeValue[String], fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "removeMember",
      Seq(classOf[String], classOf[String]),
      "DELETE",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/members/""" + "$" + """userId<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:44
  private lazy val controllers_ProjectController_progress31_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/progress")))
  )
  private lazy val controllers_ProjectController_progress31_invoker = createInvoker(
    ProjectController_2.progress(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "progress",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/progress""",
      """""",
      Seq()
    )
  )

  // @LINE:45
  private lazy val controllers_ProjectController_memberStats32_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/member-stats")))
  )
  private lazy val controllers_ProjectController_memberStats32_invoker = createInvoker(
    ProjectController_2.memberStats(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.ProjectController",
      "memberStats",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/member-stats""",
      """""",
      Seq()
    )
  )

  // @LINE:48
  private lazy val controllers_TaskController_listByProject33_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/tasks")))
  )
  private lazy val controllers_TaskController_listByProject33_invoker = createInvoker(
    TaskController_8.listByProject(fakeValue[String], fakeValue[Option[String]], fakeValue[Option[String]], fakeValue[Option[String]], fakeValue[Option[String]]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "listByProject",
      Seq(classOf[String], classOf[Option[String]], classOf[Option[String]], classOf[Option[String]], classOf[Option[String]]),
      "GET",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/tasks""",
      """ Tasks""",
      Seq()
    )
  )

  // @LINE:49
  private lazy val controllers_TaskController_create34_route = Route("POST",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/projects/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/tasks")))
  )
  private lazy val controllers_TaskController_create34_invoker = createInvoker(
    TaskController_8.create(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "create",
      Seq(classOf[String]),
      "POST",
      this.prefix + """api/projects/""" + "$" + """id<[^/]+>/tasks""",
      """""",
      Seq()
    )
  )

  // @LINE:50
  private lazy val controllers_TaskController_getById35_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/tasks/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_TaskController_getById35_invoker = createInvoker(
    TaskController_8.getById(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "getById",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/tasks/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:51
  private lazy val controllers_TaskController_update36_route = Route("PUT",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/tasks/"), DynamicPart("id", """[^/]+""", encodeable=true)))
  )
  private lazy val controllers_TaskController_update36_invoker = createInvoker(
    TaskController_8.update(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "update",
      Seq(classOf[String]),
      "PUT",
      this.prefix + """api/tasks/""" + "$" + """id<[^/]+>""",
      """""",
      Seq()
    )
  )

  // @LINE:52
  private lazy val controllers_TaskController_updateStatus37_route = Route("PATCH",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/tasks/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/status")))
  )
  private lazy val controllers_TaskController_updateStatus37_invoker = createInvoker(
    TaskController_8.updateStatus(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "updateStatus",
      Seq(classOf[String]),
      "PATCH",
      this.prefix + """api/tasks/""" + "$" + """id<[^/]+>/status""",
      """""",
      Seq()
    )
  )

  // @LINE:53
  private lazy val controllers_TaskController_history38_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/tasks/"), DynamicPart("id", """[^/]+""", encodeable=true), StaticPart("/history")))
  )
  private lazy val controllers_TaskController_history38_invoker = createInvoker(
    TaskController_8.history(fakeValue[String]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.TaskController",
      "history",
      Seq(classOf[String]),
      "GET",
      this.prefix + """api/tasks/""" + "$" + """id<[^/]+>/history""",
      """""",
      Seq()
    )
  )

  // @LINE:56
  private lazy val controllers_DashboardController_superAdmin39_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/dashboard/super-admin")))
  )
  private lazy val controllers_DashboardController_superAdmin39_invoker = createInvoker(
    DashboardController_0.superAdmin,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DashboardController",
      "superAdmin",
      Nil,
      "GET",
      this.prefix + """api/dashboard/super-admin""",
      """ Dashboards""",
      Seq()
    )
  )

  // @LINE:57
  private lazy val controllers_DashboardController_admin40_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/dashboard/admin")))
  )
  private lazy val controllers_DashboardController_admin40_invoker = createInvoker(
    DashboardController_0.admin,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DashboardController",
      "admin",
      Nil,
      "GET",
      this.prefix + """api/dashboard/admin""",
      """""",
      Seq()
    )
  )

  // @LINE:58
  private lazy val controllers_DashboardController_manager41_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/dashboard/manager")))
  )
  private lazy val controllers_DashboardController_manager41_invoker = createInvoker(
    DashboardController_0.manager,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DashboardController",
      "manager",
      Nil,
      "GET",
      this.prefix + """api/dashboard/manager""",
      """""",
      Seq()
    )
  )

  // @LINE:59
  private lazy val controllers_DashboardController_employee42_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/dashboard/employee")))
  )
  private lazy val controllers_DashboardController_employee42_invoker = createInvoker(
    DashboardController_0.employee,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.DashboardController",
      "employee",
      Nil,
      "GET",
      this.prefix + """api/dashboard/employee""",
      """""",
      Seq()
    )
  )

  // @LINE:62
  private lazy val controllers_SystemController_auditLogs43_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/audit-logs")))
  )
  private lazy val controllers_SystemController_auditLogs43_invoker = createInvoker(
    SystemController_1.auditLogs(fakeValue[Int], fakeValue[Int], fakeValue[Option[String]], fakeValue[Option[String]], fakeValue[Option[String]]),
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.SystemController",
      "auditLogs",
      Seq(classOf[Int], classOf[Int], classOf[Option[String]], classOf[Option[String]], classOf[Option[String]]),
      "GET",
      this.prefix + """api/audit-logs""",
      """ System Settings & Audit Logs""",
      Seq()
    )
  )

  // @LINE:63
  private lazy val controllers_SystemController_listSettings44_route = Route("GET",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/system/settings")))
  )
  private lazy val controllers_SystemController_listSettings44_invoker = createInvoker(
    SystemController_1.listSettings,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.SystemController",
      "listSettings",
      Nil,
      "GET",
      this.prefix + """api/system/settings""",
      """""",
      Seq()
    )
  )

  // @LINE:64
  private lazy val controllers_SystemController_updateSetting45_route = Route("PUT",
    PathPattern(List(StaticPart(this.prefix), StaticPart(this.defaultPrefix), StaticPart("api/system/settings")))
  )
  private lazy val controllers_SystemController_updateSetting45_invoker = createInvoker(
    SystemController_1.updateSetting,
    play.api.routing.HandlerDef(this.getClass.getClassLoader,
      "router",
      "controllers.SystemController",
      "updateSetting",
      Nil,
      "PUT",
      this.prefix + """api/system/settings""",
      """""",
      Seq()
    )
  )


  def routes: PartialFunction[RequestHeader, Handler] = {
  
    // @LINE:5
    case controllers_HealthController_live0_route(params@_) =>
      call { 
        controllers_HealthController_live0_invoker.call(HealthController_6.live)
      }
  
    // @LINE:6
    case controllers_HealthController_ready1_route(params@_) =>
      call { 
        controllers_HealthController_ready1_invoker.call(HealthController_6.ready)
      }
  
    // @LINE:7
    case controllers_DocsController_openApiSpec2_route(params@_) =>
      call { 
        controllers_DocsController_openApiSpec2_invoker.call(DocsController_7.openApiSpec)
      }
  
    // @LINE:8
    case controllers_DocsController_swaggerUi3_route(params@_) =>
      call { 
        controllers_DocsController_swaggerUi3_invoker.call(DocsController_7.swaggerUi)
      }
  
    // @LINE:11
    case controllers_AuthController_login4_route(params@_) =>
      call { 
        controllers_AuthController_login4_invoker.call(AuthController_3.login)
      }
  
    // @LINE:12
    case controllers_AuthController_refresh5_route(params@_) =>
      call { 
        controllers_AuthController_refresh5_invoker.call(AuthController_3.refresh)
      }
  
    // @LINE:13
    case controllers_AuthController_logout6_route(params@_) =>
      call { 
        controllers_AuthController_logout6_invoker.call(AuthController_3.logout)
      }
  
    // @LINE:14
    case controllers_AuthController_me7_route(params@_) =>
      call { 
        controllers_AuthController_me7_invoker.call(AuthController_3.me)
      }
  
    // @LINE:17
    case controllers_UserController_assignableMembers8_route(params@_) =>
      call { 
        controllers_UserController_assignableMembers8_invoker.call(UserController_5.assignableMembers)
      }
  
    // @LINE:18
    case controllers_UserController_list9_route(params@_) =>
      call(params.fromQuery[Int]("page", Some(1)), params.fromQuery[Int]("pageSize", Some(20)), params.fromQuery[Option[String]]("search", None), params.fromQuery[Option[String]]("role", None), params.fromQuery[Option[Boolean]]("isActive", None)) { (page, pageSize, search, role, isActive) =>
        controllers_UserController_list9_invoker.call(UserController_5.list(page, pageSize, search, role, isActive))
      }
  
    // @LINE:19
    case controllers_UserController_create10_route(params@_) =>
      call { 
        controllers_UserController_create10_invoker.call(UserController_5.create)
      }
  
    // @LINE:20
    case controllers_UserController_getById11_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_UserController_getById11_invoker.call(UserController_5.getById(id))
      }
  
    // @LINE:21
    case controllers_UserController_update12_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_UserController_update12_invoker.call(UserController_5.update(id))
      }
  
    // @LINE:22
    case controllers_UserController_updateRoles13_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_UserController_updateRoles13_invoker.call(UserController_5.updateRoles(id))
      }
  
    // @LINE:23
    case controllers_UserController_deletePermanent14_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_UserController_deletePermanent14_invoker.call(UserController_5.deletePermanent(id))
      }
  
    // @LINE:24
    case controllers_UserController_deactivate15_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_UserController_deactivate15_invoker.call(UserController_5.deactivate(id))
      }
  
    // @LINE:27
    case controllers_RoleController_list16_route(params@_) =>
      call { 
        controllers_RoleController_list16_invoker.call(RoleController_4.list)
      }
  
    // @LINE:28
    case controllers_RoleController_create17_route(params@_) =>
      call { 
        controllers_RoleController_create17_invoker.call(RoleController_4.create)
      }
  
    // @LINE:29
    case controllers_RoleController_update18_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_RoleController_update18_invoker.call(RoleController_4.update(id))
      }
  
    // @LINE:30
    case controllers_RoleController_listPermissions19_route(params@_) =>
      call { 
        controllers_RoleController_listPermissions19_invoker.call(RoleController_4.listPermissions)
      }
  
    // @LINE:33
    case controllers_ProjectController_list20_route(params@_) =>
      call(params.fromQuery[Int]("page", Some(1)), params.fromQuery[Int]("pageSize", Some(20)), params.fromQuery[Option[String]]("search", None), params.fromQuery[Option[String]]("status", None), params.fromQuery[Option[String]]("approvalStatus", None)) { (page, pageSize, search, status, approvalStatus) =>
        controllers_ProjectController_list20_invoker.call(ProjectController_2.list(page, pageSize, search, status, approvalStatus))
      }
  
    // @LINE:34
    case controllers_ProjectController_create21_route(params@_) =>
      call { 
        controllers_ProjectController_create21_invoker.call(ProjectController_2.create)
      }
  
    // @LINE:35
    case controllers_ProjectController_getById22_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_getById22_invoker.call(ProjectController_2.getById(id))
      }
  
    // @LINE:36
    case controllers_ProjectController_update23_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_update23_invoker.call(ProjectController_2.update(id))
      }
  
    // @LINE:37
    case controllers_ProjectController_delete24_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_delete24_invoker.call(ProjectController_2.delete(id))
      }
  
    // @LINE:38
    case controllers_ProjectController_assignManager25_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_assignManager25_invoker.call(ProjectController_2.assignManager(id))
      }
  
    // @LINE:39
    case controllers_ProjectController_approve26_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_approve26_invoker.call(ProjectController_2.approve(id))
      }
  
    // @LINE:40
    case controllers_ProjectController_reject27_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_reject27_invoker.call(ProjectController_2.reject(id))
      }
  
    // @LINE:41
    case controllers_ProjectController_listMembers28_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_listMembers28_invoker.call(ProjectController_2.listMembers(id))
      }
  
    // @LINE:42
    case controllers_ProjectController_addMember29_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_addMember29_invoker.call(ProjectController_2.addMember(id))
      }
  
    // @LINE:43
    case controllers_ProjectController_removeMember30_route(params@_) =>
      call(params.fromPath[String]("id", None), params.fromPath[String]("userId", None)) { (id, userId) =>
        controllers_ProjectController_removeMember30_invoker.call(ProjectController_2.removeMember(id, userId))
      }
  
    // @LINE:44
    case controllers_ProjectController_progress31_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_progress31_invoker.call(ProjectController_2.progress(id))
      }
  
    // @LINE:45
    case controllers_ProjectController_memberStats32_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_ProjectController_memberStats32_invoker.call(ProjectController_2.memberStats(id))
      }
  
    // @LINE:48
    case controllers_TaskController_listByProject33_route(params@_) =>
      call(params.fromPath[String]("id", None), params.fromQuery[Option[String]]("status", None), params.fromQuery[Option[String]]("priority", None), params.fromQuery[Option[String]]("assigneeId", None), params.fromQuery[Option[String]]("search", None)) { (id, status, priority, assigneeId, search) =>
        controllers_TaskController_listByProject33_invoker.call(TaskController_8.listByProject(id, status, priority, assigneeId, search))
      }
  
    // @LINE:49
    case controllers_TaskController_create34_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_TaskController_create34_invoker.call(TaskController_8.create(id))
      }
  
    // @LINE:50
    case controllers_TaskController_getById35_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_TaskController_getById35_invoker.call(TaskController_8.getById(id))
      }
  
    // @LINE:51
    case controllers_TaskController_update36_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_TaskController_update36_invoker.call(TaskController_8.update(id))
      }
  
    // @LINE:52
    case controllers_TaskController_updateStatus37_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_TaskController_updateStatus37_invoker.call(TaskController_8.updateStatus(id))
      }
  
    // @LINE:53
    case controllers_TaskController_history38_route(params@_) =>
      call(params.fromPath[String]("id", None)) { (id) =>
        controllers_TaskController_history38_invoker.call(TaskController_8.history(id))
      }
  
    // @LINE:56
    case controllers_DashboardController_superAdmin39_route(params@_) =>
      call { 
        controllers_DashboardController_superAdmin39_invoker.call(DashboardController_0.superAdmin)
      }
  
    // @LINE:57
    case controllers_DashboardController_admin40_route(params@_) =>
      call { 
        controllers_DashboardController_admin40_invoker.call(DashboardController_0.admin)
      }
  
    // @LINE:58
    case controllers_DashboardController_manager41_route(params@_) =>
      call { 
        controllers_DashboardController_manager41_invoker.call(DashboardController_0.manager)
      }
  
    // @LINE:59
    case controllers_DashboardController_employee42_route(params@_) =>
      call { 
        controllers_DashboardController_employee42_invoker.call(DashboardController_0.employee)
      }
  
    // @LINE:62
    case controllers_SystemController_auditLogs43_route(params@_) =>
      call(params.fromQuery[Int]("page", Some(1)), params.fromQuery[Int]("pageSize", Some(25)), params.fromQuery[Option[String]]("actorId", None), params.fromQuery[Option[String]]("entityType", None), params.fromQuery[Option[String]]("action", None)) { (page, pageSize, actorId, entityType, action) =>
        controllers_SystemController_auditLogs43_invoker.call(SystemController_1.auditLogs(page, pageSize, actorId, entityType, action))
      }
  
    // @LINE:63
    case controllers_SystemController_listSettings44_route(params@_) =>
      call { 
        controllers_SystemController_listSettings44_invoker.call(SystemController_1.listSettings)
      }
  
    // @LINE:64
    case controllers_SystemController_updateSetting45_route(params@_) =>
      call { 
        controllers_SystemController_updateSetting45_invoker.call(SystemController_1.updateSetting)
      }
  }
}
