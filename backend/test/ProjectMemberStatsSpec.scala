import models.{ProjectStatus, TaskPriority, TaskStatus}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.db.Databases
import repositories.{AuditRepository, ProjectRepository, TaskRepository, UserRepository}

import java.time.LocalDate
import java.util.UUID

class ProjectMemberStatsSpec extends AnyWordSpec with Matchers:

  private val dbUrlOpt = sys.env.get("TEST_DATABASE_URL")

  "ProjectRepository.getMemberStats (PostgreSQL integration)" should {
    "compute accurate per-member counts, overdue items, zero-task members, and unassigned tasks" in {
      dbUrlOpt match
        case None =>
          cancel("TEST_DATABASE_URL not set; skipping live PostgreSQL member stats test")
        case Some(url) =>
          val dbUser = sys.env.getOrElse("TEST_DATABASE_USER", "task_mgmt_user")
          val dbPass = sys.env.getOrElse("TEST_DATABASE_PASSWORD", "dev_postgres_password_change_me")
          val db = Databases(driver = "org.postgresql.Driver", url = url, config = Map("username" -> dbUser, "password" -> dbPass))
          try
            val auditRepo   = new AuditRepository(db)
            val userRepo    = new UserRepository(db)
            val projectRepo = new ProjectRepository(db)
            val taskRepo    = new TaskRepository(db, auditRepo)

            val sfx  = UUID.randomUUID().toString.take(8)
            val pm   = userRepo.createUser(s"pm-st-$sfx@test.local", "PM", "hash", Seq("PROJECT_MANAGER"), None)
            val empA = userRepo.createUser(s"a-st-$sfx@test.local", "Alice", "hash", Seq("EMPLOYEE"), None)
            val empB = userRepo.createUser(s"b-st-$sfx@test.local", "Bob", "hash", Seq("EMPLOYEE"), None)

            val proj = projectRepo.create(s"StatsProj-$sfx", "", None, None, Some(pm.id), ProjectStatus.Active, pm.id, models.ApprovalStatus.Approved, Some(pm.id))
            projectRepo.addMember(proj.id, empA.id, pm.id)
            projectRepo.addMember(proj.id, empB.id, pm.id)

            // Alice: 1 DONE, 1 DOING (overdue)
            val t1 = taskRepo.create(proj.id, "Done Task", "", Some(empA.id), pm.id, TaskPriority.High, None, Some(LocalDate.now().minusDays(2)), None, None)
            taskRepo.transitionStatus(proj.id, t1.id, TaskStatus.Doing, None, None, empA.id, false, None, None)
            taskRepo.transitionStatus(proj.id, t1.id, TaskStatus.Done, None, None, empA.id, false, None, None)

            val t2 = taskRepo.create(proj.id, "Active Overdue", "", Some(empA.id), pm.id, TaskPriority.Urgent, None, Some(LocalDate.now().minusDays(1)), None, None)
            taskRepo.transitionStatus(proj.id, t2.id, TaskStatus.Doing, None, None, empA.id, false, None, None)

            // Unassigned task
            taskRepo.create(proj.id, "Unassigned Task", "", None, pm.id, TaskPriority.Low, None, None, None, None)

            val (stats, unassigned) = projectRepo.getMemberStats(proj.id)
            unassigned shouldBe 1
            stats.size shouldBe 2

            val alice = stats.find(_.userId == empA.id).get
            alice.todoCount shouldBe 0
            alice.doingCount shouldBe 1
            alice.doneCount shouldBe 1
            alice.pendingCount shouldBe 1
            alice.overdueCount shouldBe 1
            alice.totalTasks shouldBe 2
            alice.completionPercent shouldBe 50

            val bob = stats.find(_.userId == empB.id).get
            bob.totalTasks shouldBe 0
            bob.pendingCount shouldBe 0
            bob.overdueCount shouldBe 0
            bob.completionPercent shouldBe 0
          finally
            db.shutdown()
    }
  }
