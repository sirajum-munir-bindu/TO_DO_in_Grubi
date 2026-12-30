// @GENERATOR:play-routes-compiler
// @SOURCE:conf/routes

import play.api.mvc.Call


import _root_.controllers.Assets.Asset

// @LINE:5
package controllers {

  // @LINE:62
  class ReverseSystemController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:62
    def auditLogs(page:Int = 1, pageSize:Int = 25, actorId:Option[String], entityType:Option[String], action:Option[String]): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/audit-logs" + play.core.routing.queryString(List(if(page == 1) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("page", page)), if(pageSize == 25) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("pageSize", pageSize)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("actorId", actorId)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("entityType", entityType)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("action", action)))))
    }
  
    // @LINE:63
    def listSettings: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/system/settings")
    }
  
    // @LINE:64
    def updateSetting: Call = {
      
      Call("PUT", _prefix + { _defaultPrefix } + "api/system/settings")
    }
  
  }

  // @LINE:33
  class ReverseProjectController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:45
    def memberStats(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/member-stats")
    }
  
    // @LINE:34
    def create: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/projects")
    }
  
    // @LINE:42
    def addMember(id:String): Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/members")
    }
  
    // @LINE:39
    def approve(id:String): Call = {
      
      Call("PATCH", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/approve")
    }
  
    // @LINE:33
    def list(page:Int = 1, pageSize:Int = 20, search:Option[String], status:Option[String], approvalStatus:Option[String]): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects" + play.core.routing.queryString(List(if(page == 1) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("page", page)), if(pageSize == 20) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("pageSize", pageSize)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("search", search)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("status", status)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("approvalStatus", approvalStatus)))))
    }
  
    // @LINE:35
    def getById(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:37
    def delete(id:String): Call = {
      
      Call("DELETE", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:44
    def progress(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/progress")
    }
  
    // @LINE:40
    def reject(id:String): Call = {
      
      Call("PATCH", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/reject")
    }
  
    // @LINE:36
    def update(id:String): Call = {
      
      Call("PUT", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:38
    def assignManager(id:String): Call = {
      
      Call("PATCH", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/manager")
    }
  
    // @LINE:41
    def listMembers(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/members")
    }
  
    // @LINE:43
    def removeMember(id:String, userId:String): Call = {
      
      Call("DELETE", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/members/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("userId", userId)))
    }
  
  }

  // @LINE:56
  class ReverseDashboardController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:56
    def superAdmin: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/dashboard/super-admin")
    }
  
    // @LINE:57
    def admin: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/dashboard/admin")
    }
  
    // @LINE:58
    def manager: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/dashboard/manager")
    }
  
    // @LINE:59
    def employee: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/dashboard/employee")
    }
  
  }

  // @LINE:27
  class ReverseRoleController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:27
    def list: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/roles")
    }
  
    // @LINE:28
    def create: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/roles")
    }
  
    // @LINE:29
    def update(id:String): Call = {
      
      Call("PUT", _prefix + { _defaultPrefix } + "api/roles/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:30
    def listPermissions: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/permissions")
    }
  
  }

  // @LINE:7
  class ReverseDocsController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:7
    def openApiSpec: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/openapi.yaml")
    }
  
    // @LINE:8
    def swaggerUi: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/docs")
    }
  
  }

  // @LINE:17
  class ReverseUserController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:23
    def deletePermanent(id:String): Call = {
      
      Call("DELETE", _prefix + { _defaultPrefix } + "api/users/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/permanent")
    }
  
    // @LINE:19
    def create: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/users")
    }
  
    // @LINE:22
    def updateRoles(id:String): Call = {
      
      Call("PATCH", _prefix + { _defaultPrefix } + "api/users/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/roles")
    }
  
    // @LINE:17
    def assignableMembers: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/users/assignable-members")
    }
  
    // @LINE:20
    def getById(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/users/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:21
    def update(id:String): Call = {
      
      Call("PUT", _prefix + { _defaultPrefix } + "api/users/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:24
    def deactivate(id:String): Call = {
      
      Call("DELETE", _prefix + { _defaultPrefix } + "api/users/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:18
    def list(page:Int = 1, pageSize:Int = 20, search:Option[String], role:Option[String], isActive:Option[Boolean]): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/users" + play.core.routing.queryString(List(if(page == 1) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("page", page)), if(pageSize == 20) None else Some(implicitly[play.api.mvc.QueryStringBindable[Int]].unbind("pageSize", pageSize)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("search", search)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("role", role)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[Boolean]]].unbind("isActive", isActive)))))
    }
  
  }

  // @LINE:11
  class ReverseAuthController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:11
    def login: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/auth/login")
    }
  
    // @LINE:12
    def refresh: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/auth/refresh")
    }
  
    // @LINE:13
    def logout: Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/auth/logout")
    }
  
    // @LINE:14
    def me: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/auth/me")
    }
  
  }

  // @LINE:5
  class ReverseHealthController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:5
    def live: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "health/live")
    }
  
    // @LINE:6
    def ready: Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "health/ready")
    }
  
  }

  // @LINE:48
  class ReverseTaskController(_prefix: => String) {
    def _defaultPrefix: String = {
      if (_prefix.endsWith("/")) "" else "/"
    }

  
    // @LINE:53
    def history(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/tasks/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/history")
    }
  
    // @LINE:52
    def updateStatus(id:String): Call = {
      
      Call("PATCH", _prefix + { _defaultPrefix } + "api/tasks/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/status")
    }
  
    // @LINE:48
    def listByProject(id:String, status:Option[String], priority:Option[String], assigneeId:Option[String], search:Option[String]): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/tasks" + play.core.routing.queryString(List(Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("status", status)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("priority", priority)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("assigneeId", assigneeId)), Some(implicitly[play.api.mvc.QueryStringBindable[Option[String]]].unbind("search", search)))))
    }
  
    // @LINE:49
    def create(id:String): Call = {
      
      Call("POST", _prefix + { _defaultPrefix } + "api/projects/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)) + "/tasks")
    }
  
    // @LINE:50
    def getById(id:String): Call = {
      
      Call("GET", _prefix + { _defaultPrefix } + "api/tasks/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
    // @LINE:51
    def update(id:String): Call = {
      
      Call("PUT", _prefix + { _defaultPrefix } + "api/tasks/" + play.core.routing.dynamicString(implicitly[play.api.mvc.PathBindable[String]].unbind("id", id)))
    }
  
  }


}
