package com.etpm.domain

import java.time.Instant

class RefreshToken {
    UUID id
    UUID userId
    UUID familyId
    String tokenHash
    Instant expiresAt
    Instant revokedAt
    UUID replacedBy
    String ipAddress
    String userAgent
    Instant createdAt

    static constraints = {
        userId nullable: false
        familyId nullable: false
        tokenHash nullable: false, blank: false, maxSize: 128, unique: true
        expiresAt nullable: false
        revokedAt nullable: true
        replacedBy nullable: true
        ipAddress nullable: true, maxSize: 64
        userAgent nullable: true
        createdAt nullable: true
    }

    static mapping = {
        table 'refresh_tokens'
        version false
        id column: 'id', generator: 'uuid2', type: 'pg-uuid'
        userId column: 'user_id', type: 'pg-uuid'
        familyId column: 'family_id', type: 'pg-uuid'
        tokenHash column: 'token_hash'
        expiresAt column: 'expires_at'
        revokedAt column: 'revoked_at'
        replacedBy column: 'replaced_by', type: 'pg-uuid'
        ipAddress column: 'ip_address'
        userAgent column: 'user_agent', type: 'text'
        createdAt column: 'created_at', insertable: false, updateable: false
    }
}
