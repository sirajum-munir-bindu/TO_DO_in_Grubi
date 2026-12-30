import errors.ConflictException
import models.{ProjectStatus, TaskPriority, TaskStatus}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.db.Databases
import repositories.{AuditRepository, ProjectRepository, TaskRepository, UserRepository}

import java.util.UUID
import java.util.concurrent.{CountDownLatch, Executors}
import scala.concurrent.{Await, ExecutionContext, Future}
import scala.concurrent.duration.*
import scala.util.Try

/**
 * Integration test verifying the CRITICAL business rule against a live PostgreSQL instance:
 *   - Only ONE task per project can be in DOING status.
 *   - Sequential conflict returns ConflictException (HTTP 409).
 *   - After Task 1 moves to DONE, Task 2 can move to DOING.
 *   - Simultaneous concurrent requests allow EXACTLY ONE winner and reject the rest with ConflictException (HTTP 409).
 *
 * Activated automatically when TEST_DATABASE_URL is set.
 */
class PostgresTaskConcurrencySpec extends AnyWordSpec with Matchers:

  private val dbUrlOpt = sys.env.get("TEST_DATABASE_URL")

  "TaskRepository.transitionStatus (PostgreSQL integration)" should {
    "enforce one DOING task per project sequentially and under concurrency" in {
      dbUrlOpt match
        case None =>
          cancel("TEST_DATABASE_URL not set; skipping live PostgreSQL concurrency test")
        case Some(url) =>
          val dbUser = sys.env.getOrElse("TEST_DATABASE_USER", "task_mgmt_user")
          val dbPass = sys.env.getOrElse("TEST_DATABASE_PASSWORD", "dev_postgres_password_change_me")
          val db = Databases(driver = "org.postgresql.Driver", url = url, config = Map("username" -> dbUser, "password" -> dbPass))
          try
            val auditRepo   = new AuditRepository(db)
            val userRepo    = new UserRepository(db)
            val projectRepo = new ProjectRepository(db)
            val taskRepo    = new TaskRepository(db, auditRepo)

            val suffix = UUID.randomUUID().toString.take(8)
            val pm  = userRepo.createUser(s"pm-$suffix@test.local", "PM", "hash", Seq("PROJECT_MANAGER"), None)
            val empA = userRepo.createUser(s"a-$suffix@test.local", "Emp A", "hash", Seq("EMPLOYEE"), None)
            val empB = userRepo.createUser(s"b-$suffix@test.local", "Emp B", "hash", Seq("EMPLOYEE"), None)

            val project = projectRepo.create(s"Alpha-$suffix", "Test", None, None, Some(pm.id), ProjectStatus.Active, pm.id, models.ApprovalStatus.Approved, Some(pm.id))
            projectRepo.addMember(project.id, empA.id, pm.id)
            projectRepo.addMember(project.id, empB.id, pm.id)

            val t1 = taskRepo.create(project.id, "Task 1", "", Some(empA.id), pm.id, TaskPriority.High, None, None, None, None)
            val t2 = taskRepo.create(project.id, "Task 2", "", Some(empB.id), pm.id, TaskPriority.Medium, None, None, None, None)
            val t3 = taskRepo.create(project.id, "Task 3", "", Some(empA.id), pm.id, TaskPriority.Low, None, None, None, None)

            // 1) Employee A starts Task 1
            val started = taskRepo.transitionStatus(project.id, t1.id, TaskStatus.Doing, None, None, empA.id, false, None, None)
            started.status shouldBe TaskStatus.Doing

            // 2) Employee B attempts to start Task 2 -> MUST fail with ConflictException (409)
            val ex = intercept[ConflictException] {
              taskRepo.transitionStatus(project.id, t2.id, TaskStatus.Doing, None, None, empB.id, false, None, None)
            }
            ex.errorCode shouldBe "ONE_DOING_TASK_PER_PROJECT"

            // 3) Employee A completes Task 1 -> DONE
            val completed = taskRepo.transitionStatus(project.id, t1.id, TaskStatus.Done, None, None, empA.id, false, None, None)
            completed.status shouldBe TaskStatus.Done

            // 4) Simultaneous race between Task 2 and Task 3 to enter DOING
            given ec: ExecutionContext = ExecutionContext.fromExecutor(Executors.newFixedThreadPool(4))
            val gate = new CountDownLatch(1)
            val f2 = Future {
              gate.await()
              Try(taskRepo.transitionStatus(project.id, t2.id, TaskStatus.Doing, None, None, empB.id, false, None, None))
            }
            val f3 = Future {
              gate.await()
              Try(taskRepo.transitionStatus(project.id, t3.id, TaskStatus.Doing, None, None, empA.id, false, None, None))
            }
            gate.countDown()
            val results = Await.result(Future.sequence(Seq(f2, f3)), 15.seconds)

            results.count(_.isSuccess) shouldBe 1
            val failure = results.find(_.isFailure).get.failed.get
            failure shouldBe a[ConflictException]
          finally
            db.shutdown()
    }
  }
