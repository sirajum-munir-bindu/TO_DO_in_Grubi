import models.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.util.UUID

class DomainModelSpec extends AnyWordSpec with Matchers:

  "TaskStatus.isAllowedTransition" should {
    "allow employees to move TODO -> DOING -> DONE and DOING -> TODO" in {
      TaskStatus.isAllowedTransition(TaskStatus.Todo, TaskStatus.Doing, isManagerOrSuperAdmin = false) shouldBe true
      TaskStatus.isAllowedTransition(TaskStatus.Doing, TaskStatus.Done, isManagerOrSuperAdmin = false) shouldBe true
      TaskStatus.isAllowedTransition(TaskStatus.Doing, TaskStatus.Todo, isManagerOrSuperAdmin = false) shouldBe true
    }

    "prevent employees from skipping TODO -> DONE or reopening DONE tasks" in {
      TaskStatus.isAllowedTransition(TaskStatus.Todo, TaskStatus.Done, isManagerOrSuperAdmin = false) shouldBe false
      TaskStatus.isAllowedTransition(TaskStatus.Done, TaskStatus.Todo, isManagerOrSuperAdmin = false) shouldBe false
      TaskStatus.isAllowedTransition(TaskStatus.Done, TaskStatus.Doing, isManagerOrSuperAdmin = false) shouldBe false
    }

    "allow project managers to reopen DONE -> TODO but not directly DONE -> DOING" in {
      TaskStatus.isAllowedTransition(TaskStatus.Done, TaskStatus.Todo, isManagerOrSuperAdmin = true) shouldBe true
      TaskStatus.isAllowedTransition(TaskStatus.Done, TaskStatus.Doing, isManagerOrSuperAdmin = true) shouldBe false
    }
  }

  "AuthenticatedPrincipal.hasPermission" should {
    "always grant permissions to SUPER_ADMIN" in {
      val sa = AuthenticatedPrincipal(
        userId = UUID.randomUUID(),
        email = "sa@example.com",
        fullName = "SA",
        roles = Set(RoleCodes.SuperAdmin),
        permissions = Set.empty,
        tokenJti = "jti-1"
      )
      sa.hasPermission(Permissions.AuditRead) shouldBe true
      sa.hasPermission(Permissions.RolesManage) shouldBe true
    }

    "only grant explicitly assigned permissions to EMPLOYEE" in {
      val emp = AuthenticatedPrincipal(
        userId = UUID.randomUUID(),
        email = "emp@example.com",
        fullName = "Emp",
        roles = Set(RoleCodes.Employee),
        permissions = Set(Permissions.ProjectsReadAssigned, Permissions.TasksRead, Permissions.TasksUpdateStatus),
        tokenJti = "jti-2"
      )
      emp.hasPermission(Permissions.TasksUpdateStatus) shouldBe true
      emp.hasPermission(Permissions.UsersReadAll) shouldBe false
      emp.hasPermission(Permissions.ProjectsCreate) shouldBe false
    }
  }
