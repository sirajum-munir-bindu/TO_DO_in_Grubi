package com.etpm.repository

import com.etpm.model.PagedResult
import com.etpm.model.UserRecord
import com.etpm.model.UserWithRoles
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

@CompileStatic
@Repository
class UserRepository {
    private final DbHelper db

    UserRepository(DbHelper db) {
        this.db = db
    }

    UserRecord findByEmail(String email) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
                FROM users
                WHERE LOWER(email) = LOWER(?)
                ''',
                [email]
            )
            return r == null ? null : mapUser(r)
        }
    }

    UserRecord findById(UUID id) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
                FROM users
                WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
            return r == null ? null : mapUser(r)
        }
    }

    Map<String, Object> getRolesAndPermissionsInTx(Sql sql, UUID userId) {
        List<String> roles = sql.rows(
            '''
            SELECT r.code
            FROM user_roles ur
            JOIN roles r ON r.id = ur.role_id
            WHERE ur.user_id = CAST(? AS uuid)
            ORDER BY r.code
            ''',
            [userId.toString()]
        ).collect { (String) it.get('code') }

        Set<String> perms = sql.rows(
            '''
            SELECT DISTINCT p.code
            FROM user_roles ur
            JOIN role_permissions rp ON rp.role_id = ur.role_id
            JOIN permissions p ON p.id = rp.permission_id
            WHERE ur.user_id = CAST(? AS uuid)
            ''',
            [userId.toString()]
        ).collect { (String) it.get('code') } as Set<String>

        return [roles: roles, permissions: perms] as Map<String, Object>
    }

    Map<String, Object> getRolesAndPermissions(UUID userId) {
        return db.withConnection { Sql sql ->
            return getRolesAndPermissionsInTx(sql, userId)
        }
    }

    UserWithRoles findWithRolesById(UUID id) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
                FROM users
                WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
            if (r == null) return null
            UserRecord u = mapUser(r)
            Map<String, Object> rp = getRolesAndPermissionsInTx(sql, u.id)
            return new UserWithRoles(
                id         : u.id,
                email      : u.email,
                fullName   : u.fullName,
                isActive   : u.isActive,
                roles      : (List<String>) rp.get('roles'),
                permissions: (Set<String>) rp.get('permissions'),
                lastLoginAt: u.lastLoginAt,
                createdAt  : u.createdAt,
                updatedAt  : u.updatedAt
            )
        }
    }

    UserWithRoles createUser(String email, String fullName, String passwordHash, List<String> roleCodes, UUID assignedBy) {
        return db.withTransaction { Sql sql ->
            GroovyRowResult idRow = sql.firstRow(
                '''
                INSERT INTO users (email, full_name, password_hash, is_active)
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                ''',
                [email, fullName, passwordHash]
            )
            UUID id = DbHelper.toUuid(idRow.get('id'))
            assignRolesInTx(sql, id, roleCodes, assignedBy)
            return loadUserWithRolesInTx(sql, id)
        }
    }

    void assignRolesInTx(Sql sql, UUID userId, List<String> roleCodes, UUID assignedBy) {
        sql.executeUpdate('DELETE FROM user_roles WHERE user_id = CAST(? AS uuid)', [userId.toString()])
        roleCodes?.unique()?.each { String code ->
            sql.executeUpdate(
                '''
                INSERT INTO user_roles (user_id, role_id, assigned_by)
                SELECT CAST(? AS uuid), r.id, CAST(? AS uuid)
                FROM roles r
                WHERE r.code = ?
                ''',
                [userId.toString(), assignedBy?.toString(), code]
            )
        }
    }

    UserWithRoles replaceRoles(UUID userId, List<String> roleCodes, UUID assignedBy) {
        return db.withTransaction { Sql sql ->
            assignRolesInTx(sql, userId, roleCodes, assignedBy)
            return loadUserWithRolesInTx(sql, userId)
        }
    }

    UserWithRoles updateUser(UUID id, String fullName, Boolean isActive) {
        return db.withTransaction { Sql sql ->
            if (isActive != null) {
                String deletedAtSql = isActive.booleanValue() ? 'NULL' : 'COALESCE(deleted_at, NOW())'
                sql.executeUpdate(
                    "UPDATE users SET full_name = ?, is_active = ?, deleted_at = ${deletedAtSql} WHERE id = CAST(? AS uuid)".toString(),
                    [fullName, isActive, id.toString()]
                )
            } else {
                sql.executeUpdate(
                    'UPDATE users SET full_name = ? WHERE id = CAST(? AS uuid)',
                    [fullName, id.toString()]
                )
            }
            return loadUserWithRolesInTx(sql, id)
        }
    }

    void deactivate(UUID id) {
        db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE users
                SET is_active = FALSE, deleted_at = COALESCE(deleted_at, NOW())
                WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
        }
    }

    /**
     * Returns null on successful permanent deletion, or a human-readable conflict message if referenced.
     */
    String permanentDelete(UUID id, String email) {
        return db.withTransaction { Sql sql ->
            String uid = id.toString()
            long projectRefs = DbHelper.toLong(sql.firstRow(
                'SELECT COUNT(*) AS cnt FROM projects WHERE created_by = CAST(? AS uuid) OR manager_id = CAST(? AS uuid) OR approved_by = CAST(? AS uuid)',
                [uid, uid, uid]
            ).get('cnt'))

            long taskRefs = DbHelper.toLong(sql.firstRow(
                'SELECT COUNT(*) AS cnt FROM tasks WHERE created_by = CAST(? AS uuid)', [uid]
            ).get('cnt'))

            long historyRefs = DbHelper.toLong(sql.firstRow(
                'SELECT COUNT(*) AS cnt FROM task_history WHERE changed_by = CAST(? AS uuid)', [uid]
            ).get('cnt'))

            long settingsRefs = DbHelper.toLong(sql.firstRow(
                'SELECT COUNT(*) AS cnt FROM system_settings WHERE updated_by = CAST(? AS uuid)', [uid]
            ).get('cnt'))

            long otherAssignRefs =
                DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM project_members WHERE added_by = CAST(? AS uuid) AND user_id <> CAST(? AS uuid)', [uid, uid]).get('cnt')) +
                DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM task_assignments WHERE assigned_by = CAST(? AS uuid) AND user_id <> CAST(? AS uuid)', [uid, uid]).get('cnt')) +
                DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM user_roles WHERE assigned_by = CAST(? AS uuid) AND user_id <> CAST(? AS uuid)', [uid, uid]).get('cnt'))

            List<String> parts = []
            if (projectRefs > 0) parts.add("${projectRefs} project(s)".toString())
            if (taskRefs > 0) parts.add("${taskRefs} task(s)".toString())
            if (historyRefs > 0) parts.add("${historyRefs} task history entry/entries".toString())
            if (settingsRefs > 0) parts.add("${settingsRefs} system setting(s)".toString())
            if (otherAssignRefs > 0) parts.add("${otherAssignRefs} assignment record(s)".toString())

            if (!parts.isEmpty()) {
                return "Cannot permanently delete: user is referenced by ${parts.join(', ')}. Use Deactivate instead to preserve records.".toString()
            }

            sql.executeUpdate(
                '''
                UPDATE audit_logs
                SET actor_id = NULL,
                    metadata = metadata || jsonb_build_object('deletedActorEmail', CAST(? AS text))
                WHERE actor_id = CAST(? AS uuid)
                ''',
                [email, uid]
            )
            sql.executeUpdate('DELETE FROM refresh_tokens WHERE user_id = CAST(? AS uuid)', [uid])
            sql.executeUpdate('DELETE FROM task_assignments WHERE user_id = CAST(? AS uuid)', [uid])
            sql.executeUpdate('DELETE FROM project_members WHERE user_id = CAST(? AS uuid)', [uid])
            sql.executeUpdate('DELETE FROM user_roles WHERE user_id = CAST(? AS uuid)', [uid])
            sql.executeUpdate('DELETE FROM users WHERE id = CAST(? AS uuid)', [uid])
            return null
        }
    }

    void recordLastLogin(UUID id) {
        db.withConnection { Sql sql ->
            sql.executeUpdate('UPDATE users SET last_login_at = NOW() WHERE id = CAST(? AS uuid)', [id.toString()])
        }
    }

    PagedResult<UserWithRoles> list(
        int page,
        int pageSize,
        String search,
        String roleFilter,
        Boolean isActive,
        String excludeRole = null
    ) {
        return db.withConnection { Sql sql ->
            List<String> where = ['1=1']
            List<Object> params = []

            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%${search.trim()}%".toString()
                where.add('(u.full_name ILIKE ? OR u.email ILIKE ?)')
                params.add(pattern)
                params.add(pattern)
            }
            if (isActive != null) {
                where.add('u.is_active = ?')
                params.add(isActive)
            }
            if (roleFilter != null && !roleFilter.trim().isEmpty()) {
                where.add('''EXISTS (
                    SELECT 1 FROM user_roles ur2
                    JOIN roles r2 ON r2.id = ur2.role_id
                    WHERE ur2.user_id = u.id AND r2.code = ?
                )''')
                params.add(roleFilter.trim().toUpperCase(Locale.ROOT))
            }
            if (excludeRole != null && !excludeRole.trim().isEmpty()) {
                where.add('''NOT EXISTS (
                    SELECT 1 FROM user_roles ur3
                    JOIN roles r3 ON r3.id = ur3.role_id
                    WHERE ur3.user_id = u.id AND r3.code = ?
                )''')
                params.add(excludeRole.trim())
            }

            String whereSql = where.join(' AND ')
            int offset = (page - 1) * pageSize

            long total = DbHelper.toLong(sql.firstRow("SELECT COUNT(*) AS cnt FROM users u WHERE ${whereSql}".toString(), params).get('cnt'))

            List<Object> pagedParams = new ArrayList<>(params)
            pagedParams.add(pageSize)
            pagedParams.add(offset)

            List<GroovyRowResult> rows = sql.rows(
                """
                SELECT u.id, u.email, u.full_name, u.password_hash, u.is_active,
                       u.last_login_at, u.created_at, u.updated_at, u.deleted_at
                FROM users u
                WHERE ${whereSql}
                ORDER BY u.created_at DESC
                LIMIT ? OFFSET ?
                """.toString(),
                pagedParams
            )

            List<UserWithRoles> enriched = rows.collect { GroovyRowResult r ->
                UserRecord u = mapUser(r)
                Map<String, Object> rp = getRolesAndPermissionsInTx(sql, u.id)
                new UserWithRoles(
                    id         : u.id,
                    email      : u.email,
                    fullName   : u.fullName,
                    isActive   : u.isActive,
                    roles      : (List<String>) rp.get('roles'),
                    permissions: (Set<String>) rp.get('permissions'),
                    lastLoginAt: u.lastLoginAt,
                    createdAt  : u.createdAt,
                    updatedAt  : u.updatedAt
                )
            }
            return new PagedResult<>(enriched, page, pageSize, total)
        }
    }

    long countByRoleCode(String roleCode) {
        return db.withConnection { Sql sql ->
            return DbHelper.toLong(sql.firstRow(
                '''
                SELECT COUNT(DISTINCT u.id) AS cnt
                FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id
                WHERE r.code = ? AND u.is_active = TRUE
                ''',
                [roleCode]
            ).get('cnt'))
        }
    }

    long countAllActive() {
        return db.withConnection { Sql sql ->
            return DbHelper.toLong(sql.firstRow('SELECT COUNT(*) AS cnt FROM users WHERE is_active = TRUE').get('cnt'))
        }
    }

    List<Map<String, Object>> listAssignableEmployees() {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT u.id, u.full_name, u.email,
                       COALESCE((
                         SELECT STRING_AGG(r.code, ',' ORDER BY r.code)
                         FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                         WHERE ur.user_id = u.id
                       ), '') AS roles_csv
                FROM users u
                WHERE u.is_active = TRUE
                  AND EXISTS (
                    SELECT 1 FROM user_roles ur
                    JOIN roles r ON r.id = ur.role_id
                    WHERE ur.user_id = u.id AND r.code IN ('EMPLOYEE', 'PROJECT_MANAGER')
                  )
                ORDER BY u.full_name ASC
                '''
            )
            return rows.collect { GroovyRowResult r ->
                [
                    id      : DbHelper.toUuid(r.get('id')).toString(),
                    fullName: (String) r.get('full_name'),
                    email   : (String) r.get('email'),
                    roles   : DbHelper.parseRolesCsv(r.get('roles_csv'))
                ] as Map<String, Object>
            }
        }
    }

    private UserWithRoles loadUserWithRolesInTx(Sql sql, UUID id) {
        GroovyRowResult r = sql.firstRow(
            '''
            SELECT id, email, full_name, password_hash, is_active, last_login_at, created_at, updated_at, deleted_at
            FROM users WHERE id = CAST(? AS uuid)
            ''',
            [id.toString()]
        )
        UserRecord u = mapUser(r)
        Map<String, Object> rp = getRolesAndPermissionsInTx(sql, u.id)
        return new UserWithRoles(
            id         : u.id,
            email      : u.email,
            fullName   : u.fullName,
            isActive   : u.isActive,
            roles      : (List<String>) rp.get('roles'),
            permissions: (Set<String>) rp.get('permissions'),
            lastLoginAt: u.lastLoginAt,
            createdAt  : u.createdAt,
            updatedAt  : u.updatedAt
        )
    }

    private static UserRecord mapUser(GroovyRowResult r) {
        return new UserRecord(
            id          : DbHelper.toUuid(r.get('id')),
            email       : (String) r.get('email'),
            fullName    : (String) r.get('full_name'),
            passwordHash: (String) r.get('password_hash'),
            isActive    : DbHelper.toBoolean(r.get('is_active')),
            lastLoginAt : DbHelper.toInstant(r.get('last_login_at')),
            createdAt   : DbHelper.toInstant(r.get('created_at')),
            updatedAt   : DbHelper.toInstant(r.get('updated_at')),
            deletedAt   : DbHelper.toInstant(r.get('deleted_at'))
        )
    }
}
