package com.etpm.repository

import com.etpm.model.*
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

import java.time.LocalDate

@CompileStatic
@Repository
class ProjectRepository {
    private static final String BASE_SELECT = '''
        SELECT p.id, p.name, p.description, p.start_date, p.end_date,
               p.manager_id, m.full_name AS manager_name, p.status,
               p.approval_status, p.approved_by, ap.full_name AS approved_by_name,
               p.approved_at, p.rejection_reason,
               p.created_by, p.created_at, p.updated_at, p.archived_at,
               (SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.id) AS member_count,
               (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'TODO') AS todo_count,
               (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'DOING') AS doing_count,
               (SELECT COUNT(*) FROM tasks t WHERE t.project_id = p.id AND t.status = 'DONE') AS done_count
        FROM projects p
        LEFT JOIN users m ON m.id = p.manager_id
        LEFT JOIN users ap ON ap.id = p.approved_by
    '''

    private final DbHelper db

    ProjectRepository(DbHelper db) {
        this.db = db
    }

    ProjectRecord findById(UUID id) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return r == null ? null : mapProject(r)
        }
    }

    PagedResult<ProjectRecord> list(
        int page,
        int pageSize,
        String search,
        ProjectStatus status,
        UUID managedBy,
        UUID memberUserId,
        ApprovalStatus approvalStatus = null,
        boolean onlyApprovedForMember = false
    ) {
        return db.withConnection { Sql sql ->
            List<String> where = ['1=1']
            List<Object> params = []

            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%${search.trim()}%".toString()
                where.add('(p.name ILIKE ? OR p.description ILIKE ?)')
                params.add(pattern)
                params.add(pattern)
            }
            if (status != null) {
                where.add('p.status = ?')
                params.add(status.value)
            }
            if (approvalStatus != null) {
                where.add('p.approval_status = ?')
                params.add(approvalStatus.value)
            }

            if (managedBy != null && memberUserId != null) {
                where.add("(p.manager_id = CAST(? AS uuid) OR (p.approval_status = 'APPROVED' AND EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = CAST(? AS uuid))))")
                params.add(managedBy.toString())
                params.add(memberUserId.toString())
            } else if (managedBy != null) {
                where.add('p.manager_id = CAST(? AS uuid)')
                params.add(managedBy.toString())
            } else if (memberUserId != null) {
                String approvalClause = onlyApprovedForMember ? " AND p.approval_status = 'APPROVED'" : ''
                where.add("EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = CAST(? AS uuid))${approvalClause}".toString())
                params.add(memberUserId.toString())
            }

            String whereSql = where.join(' AND ')
            int offset = (page - 1) * pageSize

            long total = DbHelper.toLong(sql.firstRow("SELECT COUNT(*) AS cnt FROM projects p WHERE ${whereSql}".toString(), params).get('cnt'))

            List<Object> pagedParams = new ArrayList<>(params)
            pagedParams.add(pageSize)
            pagedParams.add(offset)

            List<GroovyRowResult> rows = sql.rows(
                "${BASE_SELECT} WHERE ${whereSql} ORDER BY p.created_at DESC LIMIT ? OFFSET ?".toString(),
                pagedParams
            )
            return new PagedResult<>(rows.collect { mapProject(it) }, page, pageSize, total)
        }
    }

    ProjectRecord create(
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        UUID managerId,
        ProjectStatus status,
        UUID createdBy,
        ApprovalStatus approvalStatus = ApprovalStatus.PENDING_APPROVAL,
        UUID approvedBy = null,
        List<UUID> initialMemberIds = []
    ) {
        return db.withTransaction { Sql sql ->
            String approvedAtExpr = approvalStatus == ApprovalStatus.APPROVED ? 'NOW()' : 'NULL'
            GroovyRowResult idRow = sql.firstRow(
                """
                INSERT INTO projects (
                  name, description, start_date, end_date, manager_id, status,
                  approval_status, approved_by, approved_at, created_by
                )
                VALUES (
                  ?, ?, ?, ?, CAST(? AS uuid), ?,
                  ?, CAST(? AS uuid), ${approvedAtExpr}, CAST(? AS uuid)
                )
                RETURNING id
                """.toString(),
                [
                    name,
                    description,
                    DbHelper.toSqlDate(startDate),
                    DbHelper.toSqlDate(endDate),
                    managerId?.toString(),
                    status.value,
                    approvalStatus.value,
                    approvedBy?.toString(),
                    createdBy.toString()
                ]
            )
            UUID id = DbHelper.toUuid(idRow.get('id'))

            initialMemberIds?.unique()?.each { UUID uid ->
                if (uid != null) {
                    sql.executeUpdate(
                        '''
                        INSERT INTO project_members (project_id, user_id, added_by)
                        SELECT CAST(? AS uuid), u.id, CAST(? AS uuid)
                        FROM users u
                        WHERE u.id = CAST(? AS uuid) AND u.is_active = TRUE
                        ON CONFLICT (project_id, user_id) DO NOTHING
                        ''',
                        [id.toString(), createdBy.toString(), uid.toString()]
                    )
                }
            }

            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return mapProject(r)
        }
    }

    ProjectRecord approve(UUID id, UUID approvedBy) {
        return db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE projects
                SET approval_status = 'APPROVED',
                    approved_by = CAST(? AS uuid),
                    approved_at = NOW(),
                    rejection_reason = NULL
                WHERE id = CAST(? AS uuid)
                ''',
                [approvedBy.toString(), id.toString()]
            )
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return mapProject(r)
        }
    }

    ProjectRecord reject(UUID id, UUID rejectedBy, String reason) {
        return db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE projects
                SET approval_status = 'REJECTED',
                    approved_by = CAST(? AS uuid),
                    approved_at = NOW(),
                    rejection_reason = ?
                WHERE id = CAST(? AS uuid)
                ''',
                [rejectedBy.toString(), reason, id.toString()]
            )
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return mapProject(r)
        }
    }

    List<ProjectRecord> listPendingApproval() {
        return db.withConnection { Sql sql ->
            return sql.rows("${BASE_SELECT} WHERE p.approval_status = 'PENDING_APPROVAL' ORDER BY p.created_at DESC".toString())
                .collect { mapProject(it) }
        }
    }

    long countByApprovalStatus(ApprovalStatus approvalStatus) {
        return db.withConnection { Sql sql ->
            return DbHelper.toLong(sql.firstRow(
                'SELECT COUNT(*) AS cnt FROM projects WHERE approval_status = ?',
                [approvalStatus.value]
            ).get('cnt'))
        }
    }

    ProjectRecord update(UUID id, String name, String description, LocalDate startDate, LocalDate endDate, ProjectStatus status) {
        return db.withConnection { Sql sql ->
            String archivedSql = status == ProjectStatus.ARCHIVED ? 'COALESCE(archived_at, NOW())' : 'NULL'
            sql.executeUpdate(
                """
                UPDATE projects
                SET name = ?, description = ?, start_date = ?, end_date = ?, status = ?, archived_at = ${archivedSql}
                WHERE id = CAST(? AS uuid)
                """.toString(),
                [name, description, DbHelper.toSqlDate(startDate), DbHelper.toSqlDate(endDate), status.value, id.toString()]
            )
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return mapProject(r)
        }
    }

    ProjectRecord assignManager(UUID id, UUID managerId) {
        return db.withConnection { Sql sql ->
            sql.executeUpdate('UPDATE projects SET manager_id = CAST(? AS uuid) WHERE id = CAST(? AS uuid)', [managerId.toString(), id.toString()])
            GroovyRowResult r = sql.firstRow("${BASE_SELECT} WHERE p.id = CAST(? AS uuid)".toString(), [id.toString()])
            return mapProject(r)
        }
    }

    List<ProjectMemberRecord> listMembers(UUID projectId) {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT pm.project_id, pm.user_id, u.email, u.full_name, u.is_active,
                       pm.added_by, pm.joined_at,
                       COALESCE((
                         SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                         FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                         WHERE ur.user_id = u.id
                       ), '') AS roles_csv
                FROM project_members pm
                JOIN users u ON u.id = pm.user_id
                WHERE pm.project_id = CAST(? AS uuid)
                ORDER BY u.full_name ASC
                ''',
                [projectId.toString()]
            )
            return rows.collect { GroovyRowResult r ->
                new ProjectMemberRecord(
                    projectId: DbHelper.toUuid(r.get('project_id')),
                    userId   : DbHelper.toUuid(r.get('user_id')),
                    email    : (String) r.get('email'),
                    fullName : (String) r.get('full_name'),
                    roles    : DbHelper.parseRolesCsv(r.get('roles_csv')),
                    isActive : DbHelper.toBoolean(r.get('is_active')),
                    addedBy  : DbHelper.toUuid(r.get('added_by')),
                    joinedAt : DbHelper.toInstant(r.get('joined_at'))
                )
            }
        }
    }

    boolean isMember(UUID projectId, UUID userId) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT EXISTS (
                  SELECT 1 FROM project_members
                  WHERE project_id = CAST(? AS uuid) AND user_id = CAST(? AS uuid)
                ) AS present
                ''',
                [projectId.toString(), userId.toString()]
            )
            return DbHelper.toBoolean(r?.get('present'))
        }
    }

    void addMember(UUID projectId, UUID userId, UUID addedBy) {
        db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                INSERT INTO project_members (project_id, user_id, added_by)
                VALUES (CAST(? AS uuid), CAST(? AS uuid), CAST(? AS uuid))
                ON CONFLICT (project_id, user_id) DO NOTHING
                ''',
                [projectId.toString(), userId.toString(), addedBy.toString()]
            )
        }
    }

    int removeMember(UUID projectId, UUID userId) {
        return db.withConnection { Sql sql ->
            return sql.executeUpdate(
                '''
                DELETE FROM project_members
                WHERE project_id = CAST(? AS uuid) AND user_id = CAST(? AS uuid)
                ''',
                [projectId.toString(), userId.toString()]
            )
        }
    }

    Map<String, Integer> deleteProject(UUID projectId) {
        return db.withTransaction { Sql sql ->
            String pid = projectId.toString()
            sql.executeUpdate('DELETE FROM task_history WHERE project_id = CAST(? AS uuid)', [pid])
            sql.executeUpdate(
                'DELETE FROM task_assignments WHERE task_id IN (SELECT id FROM tasks WHERE project_id = CAST(? AS uuid))',
                [pid]
            )
            int deletedTasks = sql.executeUpdate('DELETE FROM tasks WHERE project_id = CAST(? AS uuid)', [pid])
            int deletedMembers = sql.executeUpdate('DELETE FROM project_members WHERE project_id = CAST(? AS uuid)', [pid])
            sql.executeUpdate('DELETE FROM projects WHERE id = CAST(? AS uuid)', [pid])
            return [deletedTasks: deletedTasks, deletedMembers: deletedMembers] as Map<String, Integer>
        }
    }

    long countAll() {
        return db.withConnection { Sql sql ->
            return DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM projects').get('cnt'))
        }
    }

    long countByStatus(ProjectStatus status) {
        return db.withConnection { Sql sql ->
            return DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM projects WHERE status = ?', [status.value]).get('cnt'))
        }
    }

    List<ProjectRecord> listAllSummaries(int limit = 20) {
        return db.withConnection { Sql sql ->
            return sql.rows("${BASE_SELECT} ORDER BY p.updated_at DESC LIMIT ?".toString(), [limit])
                .collect { mapProject(it) }
        }
    }

    List<ProjectRecord> listForManager(UUID managerId) {
        return db.withConnection { Sql sql ->
            return sql.rows("${BASE_SELECT} WHERE p.manager_id = CAST(? AS uuid) ORDER BY p.updated_at DESC".toString(), [managerId.toString()])
                .collect { mapProject(it) }
        }
    }

    List<ProjectRecord> listForMember(UUID userId) {
        return db.withConnection { Sql sql ->
            return sql.rows(
                """${BASE_SELECT}
                   WHERE p.approval_status = 'APPROVED'
                     AND EXISTS (SELECT 1 FROM project_members pm WHERE pm.project_id = p.id AND pm.user_id = CAST(? AS uuid))
                   ORDER BY p.updated_at DESC""".toString(),
                [userId.toString()]
            ).collect { mapProject(it) }
        }
    }

    Map<String, Object> getMemberStats(UUID projectId) {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT u.id AS user_id,
                       u.full_name,
                       u.email,
                       u.is_active,
                       COALESCE((
                         SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                         FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                         WHERE ur.user_id = u.id
                       ), '') AS roles_csv,
                       COUNT(t.id) FILTER (WHERE t.status = 'TODO') AS todo_count,
                       COUNT(t.id) FILTER (WHERE t.status = 'DOING') AS doing_count,
                       COUNT(t.id) FILTER (WHERE t.status = 'DONE') AS done_count,
                       COUNT(t.id) FILTER (WHERE t.status <> 'DONE' AND t.due_date IS NOT NULL AND t.due_date < CURRENT_DATE) AS overdue_count
                FROM project_members pm
                JOIN users u ON u.id = pm.user_id
                LEFT JOIN task_assignments ta ON ta.user_id = u.id AND ta.is_primary = TRUE
                LEFT JOIN tasks t ON t.id = ta.task_id AND t.project_id = pm.project_id
                WHERE pm.project_id = CAST(? AS uuid)
                GROUP BY u.id, u.full_name, u.email, u.is_active
                ORDER BY u.full_name ASC
                ''',
                [projectId.toString()]
            )

            List<ProjectMemberStatRecord> stats = rows.collect { GroovyRowResult r ->
                int todo = DbHelper.toInt(r.get('todo_count'))
                int doing = DbHelper.toInt(r.get('doing_count'))
                int done = DbHelper.toInt(r.get('done_count'))
                int overdue = DbHelper.toInt(r.get('overdue_count'))
                int pending = todo + doing
                int total = todo + doing + done
                int pct = total == 0 ? 0 : (int) Math.round((((double) done) / ((double) total)) * 100.0d)
                new ProjectMemberStatRecord(
                    userId           : DbHelper.toUuid(r.get('user_id')),
                    fullName         : (String) r.get('full_name'),
                    email            : (String) r.get('email'),
                    roles            : DbHelper.parseRolesCsv(r.get('roles_csv')),
                    isActive         : DbHelper.toBoolean(r.get('is_active')),
                    todoCount        : todo,
                    doingCount       : doing,
                    doneCount        : done,
                    pendingCount     : pending,
                    overdueCount     : overdue,
                    totalTasks       : total,
                    completionPercent: pct
                )
            }

            int unassigned = DbHelper.toInt(sql.firstRow(
                '''
                SELECT COUNT(*) AS cnt
                FROM tasks t
                WHERE t.project_id = CAST(? AS uuid)
                  AND NOT EXISTS (
                    SELECT 1 FROM task_assignments ta
                    WHERE ta.task_id = t.id AND ta.is_primary = TRUE
                  )
                ''',
                [projectId.toString()]
            ).get('cnt'))

            return [members: stats, unassignedTasks: unassigned] as Map<String, Object>
        }
    }

    private static ProjectRecord mapProject(GroovyRowResult r) {
        ProjectStatus st = ProjectStatus.fromString((String) r.get('status')) ?: ProjectStatus.PLANNING
        ApprovalStatus ap = ApprovalStatus.fromString((String) r.get('approval_status')) ?: ApprovalStatus.PENDING_APPROVAL
        return new ProjectRecord(
            id             : DbHelper.toUuid(r.get('id')),
            name           : (String) r.get('name'),
            description    : (String) (r.get('description') ?: ''),
            startDate      : DbHelper.toLocalDate(r.get('start_date')),
            endDate        : DbHelper.toLocalDate(r.get('end_date')),
            managerId      : DbHelper.toUuid(r.get('manager_id')),
            managerName    : (String) r.get('manager_name'),
            status         : st,
            approvalStatus : ap,
            approvedBy     : DbHelper.toUuid(r.get('approved_by')),
            approvedByName : (String) r.get('approved_by_name'),
            approvedAt     : DbHelper.toInstant(r.get('approved_at')),
            rejectionReason: (String) r.get('rejection_reason'),
            createdBy      : DbHelper.toUuid(r.get('created_by')),
            memberCount    : DbHelper.toInt(r.get('member_count')),
            todoCount      : DbHelper.toInt(r.get('todo_count')),
            doingCount     : DbHelper.toInt(r.get('doing_count')),
            doneCount      : DbHelper.toInt(r.get('done_count')),
            createdAt      : DbHelper.toInstant(r.get('created_at')),
            updatedAt      : DbHelper.toInstant(r.get('updated_at')),
            archivedAt     : DbHelper.toInstant(r.get('archived_at'))
        )
    }
}
