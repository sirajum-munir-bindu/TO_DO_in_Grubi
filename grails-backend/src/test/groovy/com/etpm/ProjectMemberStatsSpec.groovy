package com.etpm

import com.etpm.model.ApprovalStatus
import com.etpm.model.ProjectMemberStatRecord
import com.etpm.model.ProjectStatus
import com.etpm.model.TaskPriority
import com.etpm.model.TaskStatus
import com.etpm.repository.AuditRepository
import com.etpm.repository.DbHelper
import com.etpm.repository.ProjectRepository
import com.etpm.repository.TaskRepository
import com.etpm.repository.UserRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.jdbc.datasource.DriverManagerDataSource
import spock.lang.Requires
import spock.lang.Specification

import java.time.LocalDate

@Requires({ System.getenv('TEST_DATABASE_URL') })
class ProjectMemberStatsSpec extends Specification {

    def 'computes accurate per-member counts, overdue items, zero-task members, and unassigned tasks'() {
        given:
        DriverManagerDataSource ds = new DriverManagerDataSource(
            System.getenv('TEST_DATABASE_URL'),
            System.getenv('TEST_DATABASE_USER') ?: 'task_mgmt_user',
            System.getenv('TEST_DATABASE_PASSWORD') ?: 'dev_postgres_password_change_me'
        )
        ds.driverClassName = 'org.postgresql.Driver'
        DbHelper db = new DbHelper(ds, new DataSourceTransactionManager(ds))
        AuditRepository auditRepo = new AuditRepository(db, new ObjectMapper())
        UserRepository userRepo = new UserRepository(db)
        ProjectRepository projectRepo = new ProjectRepository(db)
        TaskRepository taskRepo = new TaskRepository(db, auditRepo)

        String sfx = UUID.randomUUID().toString().substring(0, 8)
        def pm = userRepo.createUser("pm-st-${sfx}@test.local", 'PM', 'hash', ['PROJECT_MANAGER'], null)
        def empA = userRepo.createUser("a-st-${sfx}@test.local", 'Alice', 'hash', ['EMPLOYEE'], null)
        def empB = userRepo.createUser("b-st-${sfx}@test.local", 'Bob', 'hash', ['EMPLOYEE'], null)

        def proj = projectRepo.create("StatsProj-${sfx}", '', null, null, pm.id, ProjectStatus.ACTIVE, pm.id, ApprovalStatus.APPROVED, pm.id)
        projectRepo.addMember(proj.id, empA.id, pm.id)
        projectRepo.addMember(proj.id, empB.id, pm.id)

        def t1 = taskRepo.create(proj.id, 'Done Task', '', empA.id, pm.id, TaskPriority.HIGH, null, LocalDate.now().minusDays(2), null, null)
        taskRepo.transitionStatus(proj.id, t1.id, TaskStatus.DOING, null, null, empA.id, false, null, null)
        taskRepo.transitionStatus(proj.id, t1.id, TaskStatus.DONE, null, null, empA.id, false, null, null)

        def t2 = taskRepo.create(proj.id, 'Active Overdue', '', empA.id, pm.id, TaskPriority.URGENT, null, LocalDate.now().minusDays(1), null, null)
        taskRepo.transitionStatus(proj.id, t2.id, TaskStatus.DOING, null, null, empA.id, false, null, null)

        taskRepo.create(proj.id, 'Unassigned Task', '', null, pm.id, TaskPriority.LOW, null, null, null, null)

        when:
        Map<String, Object> result = projectRepo.getMemberStats(proj.id)
        List<ProjectMemberStatRecord> stats = (List<ProjectMemberStatRecord>) result.members
        int unassigned = (int) result.unassignedTasks

        then:
        unassigned == 1
        stats.size() == 2

        ProjectMemberStatRecord alice = stats.find { it.userId == empA.id }
        alice.todoCount == 0
        alice.doingCount == 1
        alice.doneCount == 1
        alice.pendingCount == 1
        alice.overdueCount == 1
        alice.totalTasks == 2
        alice.completionPercent == 50

        ProjectMemberStatRecord bob = stats.find { it.userId == empB.id }
        bob.totalTasks == 0
        bob.pendingCount == 0
        bob.overdueCount == 0
        bob.completionPercent == 0
    }
}
