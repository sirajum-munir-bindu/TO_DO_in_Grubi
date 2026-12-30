// @GENERATOR:play-routes-compiler
// @SOURCE:conf/routes

import play.api.routing.JavaScriptReverseRoute


import _root_.controllers.Assets.Asset

// @LINE:5
package controllers.javascript {

  // @LINE:62
  class ReverseSystemController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:62
    def auditLogs: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.SystemController.auditLogs",
      """
        function(page0,pageSize1,actorId2,entityType3,action4) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/audit-logs" + _qS([(page0 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("page", page0)), (pageSize1 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("pageSize", pageSize1)), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("actorId", actorId2), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("entityType", entityType3), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("action", action4)])})
        }
      """
    )
  
    // @LINE:63
    def listSettings: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.SystemController.listSettings",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/system/settings"})
        }
      """
    )
  
    // @LINE:64
    def updateSetting: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.SystemController.updateSetting",
      """
        function() {
          return _wA({method:"PUT", url:"""" + _prefix + { _defaultPrefix } + """" + "api/system/settings"})
        }
      """
    )
  
  }

  // @LINE:33
  class ReverseProjectController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:45
    def memberStats: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.memberStats",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/member-stats"})
        }
      """
    )
  
    // @LINE:34
    def create: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.create",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects"})
        }
      """
    )
  
    // @LINE:42
    def addMember: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.addMember",
      """
        function(id0) {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/members"})
        }
      """
    )
  
    // @LINE:39
    def approve: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.approve",
      """
        function(id0) {
          return _wA({method:"PATCH", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/approve"})
        }
      """
    )
  
    // @LINE:33
    def list: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.list",
      """
        function(page0,pageSize1,search2,status3,approvalStatus4) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects" + _qS([(page0 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("page", page0)), (pageSize1 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("pageSize", pageSize1)), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("search", search2), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("status", status3), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("approvalStatus", approvalStatus4)])})
        }
      """
    )
  
    // @LINE:35
    def getById: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.getById",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:37
    def delete: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.delete",
      """
        function(id0) {
          return _wA({method:"DELETE", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:44
    def progress: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.progress",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/progress"})
        }
      """
    )
  
    // @LINE:40
    def reject: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.reject",
      """
        function(id0) {
          return _wA({method:"PATCH", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/reject"})
        }
      """
    )
  
    // @LINE:36
    def update: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.update",
      """
        function(id0) {
          return _wA({method:"PUT", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:38
    def assignManager: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.assignManager",
      """
        function(id0) {
          return _wA({method:"PATCH", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/manager"})
        }
      """
    )
  
    // @LINE:41
    def listMembers: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.listMembers",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/members"})
        }
      """
    )
  
    // @LINE:43
    def removeMember: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.ProjectController.removeMember",
      """
        function(id0,userId1) {
          return _wA({method:"DELETE", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/members/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("userId", userId1))})
        }
      """
    )
  
  }

  // @LINE:56
  class ReverseDashboardController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:56
    def superAdmin: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DashboardController.superAdmin",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/dashboard/super-admin"})
        }
      """
    )
  
    // @LINE:57
    def admin: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DashboardController.admin",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/dashboard/admin"})
        }
      """
    )
  
    // @LINE:58
    def manager: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DashboardController.manager",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/dashboard/manager"})
        }
      """
    )
  
    // @LINE:59
    def employee: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DashboardController.employee",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/dashboard/employee"})
        }
      """
    )
  
  }

  // @LINE:27
  class ReverseRoleController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:27
    def list: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.RoleController.list",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/roles"})
        }
      """
    )
  
    // @LINE:28
    def create: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.RoleController.create",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/roles"})
        }
      """
    )
  
    // @LINE:29
    def update: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.RoleController.update",
      """
        function(id0) {
          return _wA({method:"PUT", url:"""" + _prefix + { _defaultPrefix } + """" + "api/roles/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:30
    def listPermissions: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.RoleController.listPermissions",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/permissions"})
        }
      """
    )
  
  }

  // @LINE:7
  class ReverseDocsController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:7
    def openApiSpec: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DocsController.openApiSpec",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/openapi.yaml"})
        }
      """
    )
  
    // @LINE:8
    def swaggerUi: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.DocsController.swaggerUi",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/docs"})
        }
      """
    )
  
  }

  // @LINE:17
  class ReverseUserController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:23
    def deletePermanent: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.deletePermanent",
      """
        function(id0) {
          return _wA({method:"DELETE", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/permanent"})
        }
      """
    )
  
    // @LINE:19
    def create: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.create",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users"})
        }
      """
    )
  
    // @LINE:22
    def updateRoles: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.updateRoles",
      """
        function(id0) {
          return _wA({method:"PATCH", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/roles"})
        }
      """
    )
  
    // @LINE:17
    def assignableMembers: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.assignableMembers",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/assignable-members"})
        }
      """
    )
  
    // @LINE:20
    def getById: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.getById",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:21
    def update: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.update",
      """
        function(id0) {
          return _wA({method:"PUT", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:24
    def deactivate: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.deactivate",
      """
        function(id0) {
          return _wA({method:"DELETE", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:18
    def list: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.UserController.list",
      """
        function(page0,pageSize1,search2,role3,isActive4) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/users" + _qS([(page0 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("page", page0)), (pageSize1 == null ? null : (""" + implicitly[play.api.mvc.QueryStringBindable[Int]].javascriptUnbind + """)("pageSize", pageSize1)), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("search", search2), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("role", role3), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[Boolean]]].javascriptUnbind + """)("isActive", isActive4)])})
        }
      """
    )
  
  }

  // @LINE:11
  class ReverseAuthController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:11
    def login: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.AuthController.login",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/auth/login"})
        }
      """
    )
  
    // @LINE:12
    def refresh: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.AuthController.refresh",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/auth/refresh"})
        }
      """
    )
  
    // @LINE:13
    def logout: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.AuthController.logout",
      """
        function() {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/auth/logout"})
        }
      """
    )
  
    // @LINE:14
    def me: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.AuthController.me",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/auth/me"})
        }
      """
    )
  
  }

  // @LINE:5
  class ReverseHealthController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:5
    def live: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.HealthController.live",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "health/live"})
        }
      """
    )
  
    // @LINE:6
    def ready: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.HealthController.ready",
      """
        function() {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "health/ready"})
        }
      """
    )
  
  }

  // @LINE:48
  class ReverseTaskController(_prefix: => String) {

    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:53
    def history: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.history",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/tasks/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/history"})
        }
      """
    )
  
    // @LINE:52
    def updateStatus: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.updateStatus",
      """
        function(id0) {
          return _wA({method:"PATCH", url:"""" + _prefix + { _defaultPrefix } + """" + "api/tasks/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/status"})
        }
      """
    )
  
    // @LINE:48
    def listByProject: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.listByProject",
      """
        function(id0,status1,priority2,assigneeId3,search4) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/tasks" + _qS([(""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("status", status1), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("priority", priority2), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("assigneeId", assigneeId3), (""" + implicitly[play.api.mvc.QueryStringBindable[Option[String]]].javascriptUnbind + """)("search", search4)])})
        }
      """
    )
  
    // @LINE:49
    def create: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.create",
      """
        function(id0) {
          return _wA({method:"POST", url:"""" + _prefix + { _defaultPrefix } + """" + "api/projects/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0)) + "/tasks"})
        }
      """
    )
  
    // @LINE:50
    def getById: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.getById",
      """
        function(id0) {
          return _wA({method:"GET", url:"""" + _prefix + { _defaultPrefix } + """" + "api/tasks/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
    // @LINE:51
    def update: JavaScriptReverseRoute = JavaScriptReverseRoute(
      "controllers.TaskController.update",
      """
        function(id0) {
          return _wA({method:"PUT", url:"""" + _prefix + { _defaultPrefix } + """" + "api/tasks/" + encodeURIComponent((""" + implicitly[play.api.mvc.PathBindable[String]].javascriptUnbind + """)("id", id0))})
        }
      """
    )
  
  }


}
