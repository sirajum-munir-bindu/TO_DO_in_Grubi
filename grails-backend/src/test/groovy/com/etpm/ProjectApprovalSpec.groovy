package com.etpm

import com.etpm.model.ApprovalStatus
import com.etpm.model.ProjectStatus
import com.etpm.model.TaskPriority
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

@Requires({ System.getenv('TEST_DATABASE_URL') })
class ProjectApprovalSpec extends Specification {

    def 'hides PENDING_APPROVAL and REJECTED projects from members until Admin approves them'() {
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
        def admin = userRepo.createUser("adm-ap-${sfx}@test.local", 'Admin', 'hash', ['ADMIN'], null)
        def pm = userRepo.createUser("pm-ap-${sfx}@test.local", 'PM', 'hash', ['PROJECT_MANAGER'], null)
        def emp = userRepo.createUser("emp-ap-${sfx}@test.local", 'Emp', 'hash', ['EMPLOYEE'], null)

        when: 'Manager creates project WITH initial member (starts PENDING_APPROVAL)'
        def proj = projectRepo.create(
            "ApprovalProj-${sfx}", 'Needs sign-off', null, null, pm.id,
            ProjectStatus.PLANNING, pm.id, ApprovalStatus.PENDING_APPROVAL, null, [emp.id]
        )
        def task = taskRepo.create(proj.id, 'Prepare docs', '', emp.id, pm.id, TaskPriority.HIGH, null, null, null, null)

        then: 'Employee MUST NOT see the project or task yet, Admin sees it in queue'
        proj.approvalStatus == ApprovalStatus.PENDING_APPROVAL
        proj.memberCount == 1
        !projectRepo.listForMember(emp.id).any { it.id == proj.id }
        !projectRepo.list(1, 50, null, null, null, emp.id, ApprovalStatus.APPROVED, true).items.any { it.id == proj.id }
        !taskRepo.listAssignedToUser(emp.id).any { it.id == task.id }
        projectRepo.listPendingApproval().any { it.id == proj.id }

        when: 'Admin approves the project'
        def approved = projectRepo.approve(proj.id, admin.id)

        then: 'Now visible to assigned member'
        approved.approvalStatus == ApprovalStatus.APPROVED
        approved.approvedBy == admin.id
        projectRepo.listForMember(emp.id).any { it.id == proj.id }
        taskRepo.listAssignedToUser(emp.id).any { it.id == task.id }

        when: 'Admin rejects the project'
        def rejected = projectRepo.reject(proj.id, admin.id, 'Scope needs revision')

        then: 'Hidden again and reason preserved'
        rejected.approvalStatus == ApprovalStatus.REJECTED
        rejected.rejectionReason == 'Scope needs revision'
        !projectRepo.listForMember(emp.id).any { it.id == proj.id }
        !taskRepo.listAssignedToUser(emp.id).any { it.id == task.id }
    }
}
