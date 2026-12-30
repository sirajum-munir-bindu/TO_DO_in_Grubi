package com.etpm.repository

import com.etpm.model.PermissionRecord
import com.etpm.model.RoleRecord
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

@CompileStatic
@Repository
class RoleRepository {
    private final DbHelper db

    RoleRepository(DbHelper db) {
        this.db = db
    }

    List<RoleRecord> listRoles() {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT id, code, name, description, is_system, created_at, updated_at
                FROM roles
                ORDER BY is_system DESC, code ASC
                '''
            )
            return rows.collect { GroovyRowResult r ->
                UUID rid = DbHelper.toUuid(r.get('id'))
                mapRole(r, loadRolePermissions(sql, rid))
            }
        }
    }

    RoleRecord findRoleById(UUID id) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, code, name, description, is_system, created_at, updated_at
                FROM roles
                WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
            if (r == null) return null
            UUID rid = DbHelper.toUuid(r.get('id'))
            return mapRole(r, loadRolePermissions(sql, rid))
        }
    }

    Set<String> findExistingRoleCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) return [] as Set<String>
        return db.withConnection { Sql sql ->
            String placeholders = codes.collect { '?' }.join(',')
            List<Object> params = new ArrayList<Object>(codes)
            List<GroovyRowResult> rows = sql.rows("SELECT code FROM roles WHERE code IN (${placeholders})".toString(), params)
            return rows.collect { (String) it.get('code') } as Set<String>
        }
    }

    Set<String> findExistingPermissionCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) return [] as Set<String>
        return db.withConnection { Sql sql ->
            String placeholders = codes.collect { '?' }.join(',')
            List<Object> params = new ArrayList<Object>(codes)
            List<GroovyRowResult> rows = sql.rows("SELECT code FROM permissions WHERE code IN (${placeholders})".toString(), params)
            return rows.collect { (String) it.get('code') } as Set<String>
        }
    }

    List<PermissionRecord> listPermissions() {
        return db.withConnection { Sql sql ->
            List<GroovyRowResult> rows = sql.rows(
                '''
                SELECT id, code, resource, action, description
                FROM permissions
                ORDER BY resource, action
                '''
            )
            return rows.collect { GroovyRowResult r ->
                new PermissionRecord(
                    id         : DbHelper.toUuid(r.get('id')),
                    code       : (String) r.get('code'),
                    resource   : (String) r.get('resource'),
                    action     : (String) r.get('action'),
                    description: (String) r.get('description')
                )
            }
        }
    }

    RoleRecord createRole(String code, String name, String description, List<String> permissionCodes) {
        return db.withTransaction { Sql sql ->
            GroovyRowResult idRow = sql.firstRow(
                '''
                INSERT INTO roles (code, name, description, is_system)
                VALUES (?, ?, ?, FALSE)
                RETURNING id
                ''',
                [code, name, description]
            )
            UUID id = DbHelper.toUuid(idRow.get('id'))
            permissionCodes?.unique()?.each { String permCode ->
                sql.executeUpdate(
                    '''
                    INSERT INTO role_permissions (role_id, permission_id)
                    SELECT CAST(? AS uuid), p.id FROM permissions p WHERE p.code = ?
                    ON CONFLICT DO NOTHING
                    ''',
                    [id.toString(), permCode]
                )
            }
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, code, name, description, is_system, created_at, updated_at
                FROM roles WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
            return mapRole(r, loadRolePermissions(sql, id))
        }
    }

    Map<String, Object> updateRole(UUID id, String name, String description, List<String> permissionCodes) {
        return db.withTransaction { Sql sql ->
            sql.executeUpdate(
                'UPDATE roles SET name = ?, description = ? WHERE id = CAST(? AS uuid)',
                [name, description, id.toString()]
            )
            sql.executeUpdate('DELETE FROM role_permissions WHERE role_id = CAST(? AS uuid)', [id.toString()])
            permissionCodes?.unique()?.each { String permCode ->
                sql.executeUpdate(
                    '''
                    INSERT INTO role_permissions (role_id, permission_id)
                    SELECT CAST(? AS uuid), p.id FROM permissions p WHERE p.code = ?
                    ON CONFLICT DO NOTHING
                    ''',
                    [id.toString(), permCode]
                )
            }
            List<UUID> affectedUsers = sql.rows(
                'SELECT user_id FROM user_roles WHERE role_id = CAST(? AS uuid)',
                [id.toString()]
            ).collect { DbHelper.toUuid(it.get('user_id')) }

            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, code, name, description, is_system, created_at, updated_at
                FROM roles WHERE id = CAST(? AS uuid)
                ''',
                [id.toString()]
            )
            return [role: mapRole(r, loadRolePermissions(sql, id)), affectedUserIds: affectedUsers] as Map<String, Object>
        }
    }

    private static List<String> loadRolePermissions(Sql sql, UUID roleId) {
        return sql.rows(
            '''
            SELECT p.code
            FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_id = CAST(? AS uuid)
            ORDER BY p.code
            ''',
            [roleId.toString()]
        ).collect { (String) it.get('code') }
    }

    private static RoleRecord mapRole(GroovyRowResult r, List<String> permissions) {
        return new RoleRecord(
            id         : DbHelper.toUuid(r.get('id')),
            code       : (String) r.get('code'),
            name       : (String) r.get('name'),
            description: (String) r.get('description'),
            isSystem   : DbHelper.toBoolean(r.get('is_system')),
            permissions: permissions,
            createdAt  : DbHelper.toInstant(r.get('created_at')),
            updatedAt  : DbHelper.toInstant(r.get('updated_at'))
        )
    }
}
