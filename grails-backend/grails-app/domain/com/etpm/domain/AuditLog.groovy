package com.etpm.domain

import java.time.Instant

class AuditLog {
    UUID id
    UUID actorId
    String action
    String entityType
    UUID entityId
    String metadata = '{}'
    String ipAddress
    String userAgent
    Instant createdAt

    static constraints = {
        actorId nullable: true
        action nullable: false, blank: false, maxSize: 100
        entityType nullable: false, blank: false, maxSize: 64
        entityId nullable: true
        metadata nullable: false
        ipAddress nullable: true, maxSize: 64
        userAgent nullable: true
        createdAt nullable: true
    }

    static mapping = {
        table 'audit_logs'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        actorId column: 'actor_id', type: 'pg-uuid'
        action column: 'action'
        entityType column: 'entity_type'
        entityId column: 'entity_id', type: 'pg-uuid'
        metadata column: 'metadata', sqlType: 'jsonb'
        ipAddress column: 'ip_address'
        userAgent column: 'user_agent', type: 'text'
        createdAt column: 'created_at', insertable: false, updateable: false
    }
}
