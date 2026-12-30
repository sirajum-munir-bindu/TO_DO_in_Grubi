package com.etpm.repository

import com.etpm.model.AuditLogRecord
import com.etpm.model.PagedResult
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

@CompileStatic
@Repository
class AuditRepository {
    private final DbHelper db
    private final ObjectMapper objectMapper

    AuditRepository(DbHelper db, ObjectMapper objectMapper) {
        this.db = db
        this.objectMapper = objectMapper
    }

    void recordInTx(
        Sql sql,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        Map<String, Object> metadata = [:],
        String ipAddress = null,
        String userAgent = null
    ) {
        String metaJson = objectMapper.writeValueAsString(metadata ?: [:])
        sql.executeUpdate(
            '''
            INSERT INTO audit_logs (actor_id, action, entity_type, entity_id, metadata, ip_address, user_agent)
            VALUES (CAST(? AS uuid), ?, ?, CAST(? AS uuid), CAST(? AS jsonb), ?, ?)
            ''',
            [actorId?.toString(), action, entityType, entityId?.toString(), metaJson, ipAddress, userAgent]
        )
    }

    void record(
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        Map<String, Object> metadata = [:],
        String ipAddress = null,
        String userAgent = null
    ) {
        db.withConnection { Sql sql ->
            recordInTx(sql, actorId, action, entityType, entityId, metadata, ipAddress, userAgent)
        }
    }

    PagedResult<AuditLogRecord> list(int page, int pageSize, UUID actorId, String entityType, String action) {
        return db.withConnection { Sql sql ->
            List<String> where = ['1=1']
            List<Object> params = []

            if (actorId != null) {
                where.add('al.actor_id = CAST(? AS uuid)')
                params.add(actorId.toString())
            }
            if (entityType != null && !entityType.trim().isEmpty()) {
                where.add('al.entity_type = ?')
                params.add(entityType.trim())
            }
            if (action != null && !action.trim().isEmpty()) {
                where.add('al.action ILIKE ?')
                params.add("%${action.trim()}%".toString())
            }

            String whereSql = where.join(' AND ')
            int offset = (page - 1) * pageSize

            GroovyRowResult countRow = sql.firstRow("SELECT COUNT(*) AS cnt FROM audit_logs al WHERE ${whereSql}".toString(), params)
            long total = DbHelper.toLong(countRow?.get('cnt'))

            List<Object> pagedParams = new ArrayList<>(params)
            pagedParams.add(pageSize)
            pagedParams.add(offset)

            List<GroovyRowResult> rows = sql.rows(
                """
                SELECT al.id, al.actor_id, u.email AS actor_email, al.action, al.entity_type,
                       al.entity_id, al.metadata::text AS metadata_text, al.ip_address,
                       al.user_agent, al.created_at
                FROM audit_logs al
                LEFT JOIN users u ON u.id = al.actor_id
                WHERE ${whereSql}
                ORDER BY al.created_at DESC
                LIMIT ? OFFSET ?
                """.toString(),
                pagedParams
            )

            List<AuditLogRecord> items = rows.collect { GroovyRowResult r -> mapRow(r) }
            return new PagedResult<>(items, page, pageSize, total)
        }
    }

    private static AuditLogRecord mapRow(GroovyRowResult r) {
        return new AuditLogRecord(
            id          : DbHelper.toUuid(r.get('id')),
            actorId     : DbHelper.toUuid(r.get('actor_id')),
            actorEmail  : (String) r.get('actor_email'),
            action      : (String) r.get('action'),
            entityType  : (String) r.get('entity_type'),
            entityId    : DbHelper.toUuid(r.get('entity_id')),
            metadataJson: (String) (r.get('metadata_text') ?: '{}'),
            ipAddress   : (String) r.get('ip_address'),
            userAgent   : (String) r.get('user_agent'),
            createdAt   : DbHelper.toInstant(r.get('created_at'))
        )
    }
}
