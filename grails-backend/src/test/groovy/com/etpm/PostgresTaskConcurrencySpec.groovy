package com.etpm

import com.etpm.errors.ConflictException
import com.etpm.model.ApprovalStatus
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

import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

@Requires({ System.getenv('TEST_DATABASE_URL') })
class PostgresTaskConcurrencySpec extends Specification {

    def 'enforces one DOING task per project sequentially and under concurrency'() {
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

        String suffix = UUID.randomUUID().toString().substring(0, 8)
        def pm = userRepo.createUser("pm-${suffix}@test.local", 'PM', 'hash', ['PROJECT_MANAGER'], null)
        def empA = userRepo.createUser("a-${suffix}@test.local", 'Emp A', 'hash', ['EMPLOYEE'], null)
        def empB = userRepo.createUser("b-${suffix}@test.local", 'Emp B', 'hash', ['EMPLOYEE'], null)

        def project = projectRepo.create("Alpha-${suffix}", 'Test', null, null, pm.id, ProjectStatus.ACTIVE, pm.id, ApprovalStatus.APPROVED, pm.id)
        projectRepo.addMember(project.id, empA.id, pm.id)
        projectRepo.addMember(project.id, empB.id, pm.id)

        def t1 = taskRepo.create(project.id, 'Task 1', '', empA.id, pm.id, TaskPriority.HIGH, null, null, null, null)
        def t2 = taskRepo.create(project.id, 'Task 2', '', empB.id, pm.id, TaskPriority.MEDIUM, null, null, null, null)
        def t3 = taskRepo.create(project.id, 'Task 3', '', empA.id, pm.id, TaskPriority.LOW, null, null, null, null)

        when: '1) Employee A starts Task 1'
        def started = taskRepo.transitionStatus(project.id, t1.id, TaskStatus.DOING, null, null, empA.id, false, null, null)

        then:
        started.status == TaskStatus.DOING

        when: '2) Employee B attempts to start Task 2 while Task 1 is DOING'
        taskRepo.transitionStatus(project.id, t2.id, TaskStatus.DOING, null, null, empB.id, false, null, null)

        then:
        ConflictException ex = thrown(ConflictException)
        ex.errorCode == 'ONE_DOING_TASK_PER_PROJECT'

        when: '3) Employee A completes Task 1'
        def completed = taskRepo.transitionStatus(project.id, t1.id, TaskStatus.DONE, null, null, empA.id, false, null, null)

        then:
        completed.status == TaskStatus.DONE

        when: '4) Simultaneous race between Task 2 and Task 3 to enter DOING'
        def pool = Executors.newFixedThreadPool(4)
        CountDownLatch gate = new CountDownLatch(1)
        List<Throwable> errors = Collections.synchronizedList([])
        int successes = 0
        Object lock = new Object()

        try {
            Callable<Boolean> c2 = new Callable<Boolean>() {
                @Override
                Boolean call() {
                    gate.await()
                    try {
                        taskRepo.transitionStatus(project.id, t2.id, TaskStatus.DOING, null, null, empB.id, false, null, null)
                        return Boolean.TRUE
                    } catch (Throwable t) {
                        errors.add(t)
                        return Boolean.FALSE
                    }
                }
            }
            Callable<Boolean> c3 = new Callable<Boolean>() {
                @Override
                Boolean call() {
                    gate.await()
                    try {
                        taskRepo.transitionStatus(project.id, t3.id, TaskStatus.DOING, null, null, empA.id, false, null, null)
                        return Boolean.TRUE
                    } catch (Throwable t) {
                        errors.add(t)
                        return Boolean.FALSE
                    }
                }
            }
            Future<Boolean> f2 = pool.submit(c2)
            Future<Boolean> f3 = pool.submit(c3)
            gate.countDown()
            if (f2.get(15, TimeUnit.SECONDS)) {
                synchronized (lock) { successes++ }
            }
            if (f3.get(15, TimeUnit.SECONDS)) {
                synchronized (lock) { successes++ }
            }
        } finally {
            pool.shutdownNow()
        }

        then: 'Exactly ONE winner succeeds and the other fails with ConflictException'
        if (successes != 1) {
            errors.each { Throwable t -> t.printStackTrace() }
        }
        successes == 1
        errors.size() == 1
        errors[0] instanceof ConflictException
        ((ConflictException) errors[0]).errorCode == 'ONE_DOING_TASK_PER_PROJECT'
    }
}
