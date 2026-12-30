package com.etpm.repository

import com.etpm.errors.ConflictException
import com.etpm.errors.NotFoundException
import com.etpm.model.TaskHistoryRecord
import com.etpm.model.TaskPriority
import com.etpm.model.TaskRecord
import com.etpm.model.TaskStatus
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.postgresql.util.PSQLException
import org.springframework.stereotype.Repository

import java.time.LocalDate

@CompileStatic
@Repository
class TaskRepository {
    private static final String BASE_SELECT = '''
        SELECT t.id, t.project_id, p.name AS project_name, t.title, t.description,
               ta.user_id AS assignee_id, au.full_name AS assignee_name, au.email AS assignee_email,
               t.created_by, cu.full_name AS created_by_name,
               t.priority, t.status, t.start_date, t.due_date, t.completed_at,
               t.version, t.created_at, t.updated_at
        FROM tasks t
        JOIN projects p ON p.id = t.project_id
        LEFT JOIN task_assignments ta ON ta.task_id = t.id AND ta.is_primary = TRUE
        LEFT JOIN users au ON au.id = ta.user_id
        LEFT JOIN users cu ON cu.id = t.created_by
    '''

    private final DbHelper db
    private final AuditRepository auditRepository

    TaskRepository(DbHelper db, AuditRepository auditRepository) {
        this.db = db
        this.auditRepository = auditRepository
    }

    TaskRecord findById(UUID id) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE t.id = CAST(? AS uuid)".toString(), [id.toString()])
            return r == null ? null : mapTask(r)
        }
    }

    List<TaskRecord> listByProject(
        UUID projectId,
        TaskStatus status,
        TaskPriority priority,
        UUID assigneeId,
        String search
    ) {
        return db.withConnection { Sql sql ->
            List<String> where = ['t.project_id = CAST(? AS uuid)']
            List<Object> params = [projectId.toString()]

            if (status != null) {
                where.add('t.status = ?')
                params.add(status.value)
            }
            if (priority != null) {
                where.add('t.priority = ?')
                params.add(priority.value)
            }
            if (assigneeId != null) {
                where.add('ta.user_id = CAST(? AS uuid)')
                params.add(assigneeId.toString())
            }
            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%${search.trim()}%".toString()
                where.add('(t.title ILIKE ? OR t.description ILIKE ?)')
                params.add(pattern)
                params.add(pattern)
            }

            String whereSql = where.join(' AND ')
            List<GroovyRowResult> rows = sql.rows(
                """${BASE_SELECT}
                   WHERE ${whereSql}
                   ORDER BY
                     CASE t.priority WHEN 'URGENT' THEN 1 WHEN 'HIGH' THEN 2 WHEN 'MEDIUM' THEN 3 ELSE 4 END,
                     t.due_date ASC NULLS LAST,
                     t.created_at DESC""".toString(),
                params
            )
            return rows.collect { mapTask(it) }
        }
    }

    TaskRecord create(
        UUID projectId,
        String title,
        String description,
        UUID assigneeId,
        UUID createdBy,
        TaskPriority priority,
        LocalDate startDate,
        LocalDate dueDate,
        String ipAddress,
        String userAgent
    ) {
        return db.withTransaction { Sql sql ->
            GroovyRowResult idRow = sql.firstRow(
                '''
                INSERT INTO tasks (project_id, title, description, created_by, priority, status, start_date, due_date)
                VALUES (CAST(? AS uuid), ?, ?, CAST(? AS uuid), ?, 'TODO', ?, ?)
                RETURNING id
                ''',
                [
                    projectId.toString(),
                    title,
                    description,
                    createdBy.toString(),
                    priority.value,
                    DbHelper.toSqlDate(startDate),
                    DbHelper.toSqlDate(dueDate)
                ]
            )
            UUID taskId = DbHelper.toUuid(idRow.get('id'))

            if (assigneeId != null) {
                sql.executeUpdate(
                    '''
                    INSERT INTO task_assignments (task_id, user_id, is_primary, assigned_by)
                    VALUES (CAST(? AS uuid), CAST(? AS uuid), TRUE, CAST(? AS uuid))
                    ''',
                    [taskId.toString(), assigneeId.toString(), createdBy.toString()]
                )
            }

            sql.executeUpdate(
                '''
                INSERT INTO task_history (task_id, project_id, changed_by, from_status, to_status, note)
                VALUES (CAST(? AS uuid), CAST(? AS uuid), CAST(? AS uuid), NULL, 'TODO', 'Task created')
                ''',
                [taskId.toString(), projectId.toString(), createdBy.toString()]
            )

            auditRepository.recordInTx(
                sql,
                createdBy,
                'TASK_CREATED',
                'task',
                taskId,
                [projectId: projectId.toString(), title: title, priority: priority.value] as Map<String, Object>,
                ipAddress,
                userAgent
            )

            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE t.id = CAST(? AS uuid)".toString(), [taskId.toString()])
            return mapTask(r)
        }
    }

    TaskRecord update(
        UUID taskId,
        String title,
        String description,
        UUID assigneeId,
        TaskPriority priority,
        LocalDate startDate,
        LocalDate dueDate,
        UUID updatedBy,
        String ipAddress,
        String userAgent
    ) {
        return db.withTransaction { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE tasks
                SET title = ?, description = ?, priority = ?,
                    start_date = ?, due_date = ?, version = version + 1
                WHERE id = CAST(? AS uuid)
                ''',
                [
                    title,
                    description,
                    priority.value,
                    DbHelper.toSqlDate(startDate),
                    DbHelper.toSqlDate(dueDate),
                    taskId.toString()
                ]
            )

            sql.executeUpdate('DELETE FROM task_assignments WHERE task_id = CAST(? AS uuid)', [taskId.toString()])
            if (assigneeId != null) {
                sql.executeUpdate(
                    '''
                    INSERT INTO task_assignments (task_id, user_id, is_primary, assigned_by)
                    VALUES (CAST(? AS uuid), CAST(? AS uuid), TRUE, CAST(? AS uuid))
                    ''',
                    [taskId.toString(), assigneeId.toString(), updatedBy.toString()]
                )
            }

            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE t.id = CAST(? AS uuid)".toString(), [taskId.toString()])
            auditRepository.recordInTx(
                sql,
                updatedBy,
                'TASK_UPDATED',
                'task',
                taskId,
                [title: title, priority: priority.value, assigneeId: assigneeId?.toString()] as Map<String, Object>,
                ipAddress,
                userAgent
            )
            return mapTask(r)
        }
    }

    /**
     * Atomically transitions a task's status while strictly enforcing:
     *  1) Project-row pessimistic lock (SELECT ... FOR UPDATE) to serialize concurrent transitions
     *  2) Optional optimistic version check
     *  3) Explicit check for an existing DOING task in the same project -> HTTP 409 Conflict
     *  4) PostgreSQL partial unique index uq_tasks_one_doing_per_project (SQLSTATE 23505) as defense-in-depth
     *  5) Immutable task_history + audit_logs entries inside the same transaction
     */
    TaskRecord transitionStatus(
        UUID projectId,
        UUID taskId,
        TaskStatus toStatus,
        Integer expectedVersion,
        String note,
        UUID actorId,
        boolean isManagerOrSuperAdmin,
        String ipAddress,
        String userAgent
    ) {
        try {
            return db.withTransaction { Sql sql ->
                String pid = projectId.toString()
                String tid = taskId.toString()

                GroovyRowResult lockedProject = sql.firstRow(
                    'SELECT id FROM projects WHERE id = CAST(? AS uuid) FOR UPDATE',
                    [pid]
                )
                if (lockedProject == null) {
                    throw new NotFoundException('Project not found')
                }

                GroovyRowResult currentRow = sql.firstRow(
                    '''
                    SELECT status, version FROM tasks
                    WHERE id = CAST(? AS uuid) AND project_id = CAST(? AS uuid)
                    FOR UPDATE
                    ''',
                    [tid, pid]
                )
                if (currentRow == null) {
                    throw new NotFoundException('Task not found')
                }

                TaskStatus fromStatus = TaskStatus.fromString((String) currentRow.get('status')) ?: TaskStatus.TODO
                int currentVersion = DbHelper.toInt(currentRow.get('version'))

                if (expectedVersion != null && expectedVersion.intValue() != currentVersion) {
                    throw new ConflictException(
                        'Task was modified by another user. Please refresh the board and try again.',
                        'OPTIMISTIC_LOCK_CONFLICT',
                        [currentVersion: currentVersion] as Map<String, Object>
                    )
                }

                if (!TaskStatus.isAllowedTransition(fromStatus, toStatus, isManagerOrSuperAdmin)) {
                    throw new ConflictException(
                        "Transition from ${fromStatus.value} to ${toStatus.value} is not allowed for your role.",
                        'INVALID_STATUS_TRANSITION',
                        [fromStatus: fromStatus.value, toStatus: toStatus.value] as Map<String, Object>
                    )
                }

                if (fromStatus != toStatus) {
                    if (toStatus == TaskStatus.DOING) {
                        GroovyRowResult blocking = sql.firstRow(
                            '''
                            SELECT t.id, t.title, au.full_name AS assignee_name
                            FROM tasks t
                            LEFT JOIN task_assignments ta ON ta.task_id = t.id AND ta.is_primary = TRUE
                            LEFT JOIN users au ON au.id = ta.user_id
                            WHERE t.project_id = CAST(? AS uuid)
                              AND t.status = 'DOING'
                              AND t.id <> CAST(? AS uuid)
                            LIMIT 1
                            ''',
                            [pid, tid]
                        )
                        if (blocking != null) {
                            String bId = DbHelper.toUuid(blocking.get('id')).toString()
                            String bTitle = (String) blocking.get('title')
                            String bAssignee = (String) (blocking.get('assignee_name') ?: 'Unassigned')
                            throw new ConflictException(
                                "Only one task can be in DOING status per project. '${bTitle}' is currently active.",
                                'ONE_DOING_TASK_PER_PROJECT',
                                [
                                    blockingTaskId   : bId,
                                    blockingTaskTitle: bTitle,
                                    blockingAssignee : bAssignee
                                ] as Map<String, Object>
                            )
                        }
                    }

                    String completedAtExpr = toStatus == TaskStatus.DONE ? 'NOW()' : 'NULL'
                    sql.executeUpdate(
                        """
                        UPDATE tasks
                        SET status = ?, completed_at = ${completedAtExpr}, version = version + 1
                        WHERE id = CAST(? AS uuid)
                        """.toString(),
                        [toStatus.value, tid]
                    )

                    sql.executeUpdate(
                        '''
                        INSERT INTO task_history (task_id, project_id, changed_by, from_status, to_status, note)
                        VALUES (CAST(? AS uuid), CAST(? AS uuid), CAST(? AS uuid), ?, ?, ?)
                        ''',
                        [tid, pid, actorId.toString(), fromStatus.value, toStatus.value, note]
                    )

                    auditRepository.recordInTx(
                        sql,
                        actorId,
                        'TASK_STATUS_CHANGED',
                        'task',
                        taskId,
                        [
                            projectId : pid,
                            fromStatus: fromStatus.value,
                            toStatus  : toStatus.value,
                            note      : note
                        ] as Map<String, Object>,
                        ipAddress,
                        userAgent
                    )
                }

                GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE t.id = CAST(? AS uuid)".toString(), [tid])
                return mapTask(r)
            }
        } catch (RuntimeException ex) {
            PSQLException psql = findPsqlCause(ex)
            if (psql != null && '23505' == psql.SQLState) {
                throw new ConflictException(
                    'Another task in this project is already in DOING status. Complete or pause it first.',
                    'ONE_DOING_TASK_PER_PROJECT'
                )
            }
            throw ex
        }
    }

    List<TaskHistoryRecord> listHistory(UUID taskId) {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT th.id, th.task_id, th.project_id, th.changed_by, u.full_name AS changed_by_name,
                       th.from_status, th.to_status, th.note, th.changed_at
                FROM task_history th
                LEFT JOIN users u ON u.id = th.changed_by
                WHERE th.task_id = CAST(? AS uuid)
                ORDER BY th.changed_at DESC
                ''',
                [taskId.toString()]
            )
            return rows.collect { GroovyRowResult r ->
                new TaskHistoryRecord(
                    id           : DbHelper.toUuid(r.get('id')),
                    taskId       : DbHelper.toUuid(r.get('task_id')),
                    projectId    : DbHelper.toUuid(r.get('project_id')),
                    changedBy    : DbHelper.toUuid(r.get('changed_by')),
                    changedByName: (String) r.get('changed_by_name'),
                    fromStatus   : (String) r.get('from_status'),
                    toStatus     : (String) r.get('to_status'),
                    note         : (String) r.get('note'),
                    changedAt    : DbHelper.toInstant(r.get('changed_at'))
                )
            }
        }
    }

    List<TaskRecord> listAssignedToUser(UUID userId) {
        return db.withConnection { Sql sql ->
            return sql.rows(
                """${BASE_SELECT}
                   WHERE ta.user_id = CAST(? AS uuid)
                     AND p.approval_status = 'APPROVED'
                   ORDER BY t.updated_at DESC""".toString(),
                [userId.toString()]
            ).collect { mapTask(it) }
        }
    }

    Map<String, Long> countByStatusForManager(UUID managerId) {
        return db.withConnection { Sql sql ->
            Map<String, Long> counts = [:]
            sql.rows(
                '''
                SELECT t.status, COUNT(*) AS cnt
                FROM tasks t
                JOIN projects p ON p.id = t.project_id
                WHERE p.manager_id = CAST(? AS uuid)
                GROUP BY t.status
                ''',
                [managerId.toString()]
            ).each { GroovyRowResult r ->
                counts.put((String) r.get('status'), DbHelper.toLong(r.get('cnt')))
            }
            return counts
        }
    }

    Map<String, Long> countByStatusGlobal() {
        return db.withConnection { Sql sql ->
            Map<String, Long> counts = [:]
            sql.rows('SELECT status, COUNT(*) AS cnt FROM tasks GROUP BY status').each { GroovyRowResult r ->
                counts.put((String) r.get('status'), DbHelper.toLong(r.get('cnt')))
            }
            return counts
        }
    }

    private static PSQLException findPsqlCause(Throwable t) {
        Throwable curr = t
        int depth = 0
        while (curr != null && depth < 15) {
            if (curr instanceof PSQLException) return (PSQLException) curr
            curr = curr.cause
            depth++
        }
        return null
    }

    private static TaskRecord mapTask(GroovyRowResult r) {
        return new TaskRecord(
            id           : DbHelper.toUuid(r.get('id')),
            projectId    : DbHelper.toUuid(r.get('project_id')),
            projectName  : (String) r.get('project_name'),
            title        : (String) r.get('title'),
            description  : (String) (r.get('description') ?: ''),
            assigneeId   : DbHelper.toUuid(r.get('assignee_id')),
            assigneeName : (String) r.get('assignee_name'),
            assigneeEmail: (String) r.get('assignee_email'),
            createdBy    : DbHelper.toUuid(r.get('created_by')),
            createdByName: (String) r.get('created_by_name'),
            priority     : TaskPriority.fromString((String) r.get('priority')) ?: TaskPriority.MEDIUM,
            status       : TaskStatus.fromString((String) r.get('status')) ?: TaskStatus.TODO,
            startDate    : DbHelper.toLocalDate(r.get('start_date')),
            dueDate      : DbHelper.toLocalDate(r.get('due_date')),
            completedAt  : DbHelper.toInstant(r.get('completed_at')),
            version      : DbHelper.toInt(r.get('version')),
            createdAt    : DbHelper.toInstant(r.get('created_at')),
            updatedAt    : DbHelper.toInstant(r.get('updated_at'))
        )
    }
}
