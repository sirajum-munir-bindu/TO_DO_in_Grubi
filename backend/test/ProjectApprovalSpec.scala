import models.{ApprovalStatus, ProjectStatus, TaskPriority}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.db.Databases
import repositories.{AuditRepository, ProjectRepository, TaskRepository, UserRepository}

import java.util.UUID

class ProjectApprovalSpec extends AnyWordSpec with Matchers:

  private val dbUrlOpt = sys.env.get("TEST_DATABASE_URL")

  "Project Approval Workflow (PostgreSQL integration)" should {
    "hide PENDING_APPROVAL and REJECTED projects from members until Admin approves them" in {
      dbUrlOpt match
        case None =>
          cancel("TEST_DATABASE_URL not set; skipping live PostgreSQL approval workflow test")
        case Some(url) =>
          val dbUser = sys.env.getOrElse("TEST_DATABASE_USER", "task_mgmt_user")
          val dbPass = sys.env.getOrElse("TEST_DATABASE_PASSWORD", "dev_postgres_password_change_me")
          val db = Databases(driver = "org.postgresql.Driver", url = url, config = Map("username" -> dbUser, "password" -> dbPass))
          try
            val auditRepo   = new AuditRepository(db)
            val userRepo    = new UserRepository(db)
            val projectRepo = new ProjectRepository(db)
            val taskRepo    = new TaskRepository(db, auditRepo)

            val sfx   = UUID.randomUUID().toString.take(8)
            val admin = userRepo.createUser(s"adm-ap-$sfx@test.local", "Admin", "hash", Seq("ADMIN"), None)
            val pm    = userRepo.createUser(s"pm-ap-$sfx@test.local", "PM", "hash", Seq("PROJECT_MANAGER"), None)
            val emp   = userRepo.createUser(s"emp-ap-$sfx@test.local", "Emp", "hash", Seq("EMPLOYEE"), None)

            // 1. Manager creates project WITH initial member (starts PENDING_APPROVAL)
            val proj = projectRepo.create(
              name             = s"ApprovalProj-$sfx",
              description      = "Needs sign-off",
              startDate        = None,
              endDate          = None,
              managerId        = Some(pm.id),
              status           = ProjectStatus.Planning,
              createdBy        = pm.id,
              approvalStatus   = ApprovalStatus.PendingApproval,
              approvedBy       = None,
              initialMemberIds = Seq(emp.id)
            )
            proj.approvalStatus shouldBe ApprovalStatus.PendingApproval
            proj.memberCount shouldBe 1

            // 2. Manager assigns work to the member while pending approval
            val task = taskRepo.create(proj.id, "Prepare docs", "", Some(emp.id), pm.id, TaskPriority.High, None, None, None, None)

            // 3. Employee MUST NOT see the project or task yet
            projectRepo.listForMember(emp.id).exists(_.id == proj.id) shouldBe false
            projectRepo.list(1, 50, None, None, None, Some(emp.id), Some(ApprovalStatus.Approved), onlyApprovedForMember = true)
              .items.exists(_.id == proj.id) shouldBe false
            taskRepo.listAssignedToUser(emp.id).exists(_.id == task.id) shouldBe false

            // Admin sees it in pending approval queue
            projectRepo.listPendingApproval().exists(_.id == proj.id) shouldBe true

            // 4. Admin approves the project -> now visible to member!
            val approved = projectRepo.approve(proj.id, admin.id)
            approved.approvalStatus shouldBe ApprovalStatus.Approved
            approved.approvedBy shouldBe Some(admin.id)

            projectRepo.listForMember(emp.id).exists(_.id == proj.id) shouldBe true
            taskRepo.listAssignedToUser(emp.id).exists(_.id == task.id) shouldBe true

            // 5. Rejecting hides it again and preserves reason
            val rejected = projectRepo.reject(proj.id, admin.id, Some("Scope needs revision"))
            rejected.approvalStatus shouldBe ApprovalStatus.Rejected
            rejected.rejectionReason shouldBe Some("Scope needs revision")
            projectRepo.listForMember(emp.id).exists(_.id == proj.id) shouldBe false
            taskRepo.listAssignedToUser(emp.id).exists(_.id == task.id) shouldBe false
          finally
            db.shutdown()
    }
  }
