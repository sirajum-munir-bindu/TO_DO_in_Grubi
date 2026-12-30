package com.etpm.repository

import com.etpm.model.RefreshTokenRecord
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.transform.CompileStatic
import org.springframework.stereotype.Repository

import java.time.Instant

@CompileStatic
@Repository
class RefreshTokenRepository {
    private final DbHelper db

    RefreshTokenRepository(DbHelper db) {
        this.db = db
    }

    UUID create(UUID userId, UUID familyId, String tokenHash, Instant expiresAt, String ipAddress, String userAgent) {
        return db.withConnection { Sql sql ->
            GroovyRowResult row = sql.firstRow(
                '''
                INSERT INTO refresh_tokens (user_id, family_id, token_hash, expires_at, ip_address, user_agent)
                VALUES (CAST(? AS uuid), CAST(? AS uuid), ?, ?, ?, ?)
                RETURNING id
                ''',
                [userId.toString(), familyId.toString(), tokenHash, DbHelper.toTimestamp(expiresAt), ipAddress, userAgent]
            )
            return DbHelper.toUuid(row.get('id'))
        }
    }

    RefreshTokenRecord findByHash(String tokenHash) {
        return db.withConnection { Sql sql ->
            GroovyRowResult r = sql.firstRow(
                '''
                SELECT id, user_id, family_id, token_hash, expires_at, revoked_at, replaced_by
                FROM refresh_tokens
                WHERE token_hash = ?
                ''',
                [tokenHash]
            )
            if (r == null) return null
            return new RefreshTokenRecord(
                id        : DbHelper.toUuid(r.get('id')),
                userId    : DbHelper.toUuid(r.get('user_id')),
                familyId  : DbHelper.toUuid(r.get('family_id')),
                tokenHash : (String) r.get('token_hash'),
                expiresAt : DbHelper.toInstant(r.get('expires_at')),
                revokedAt : DbHelper.toInstant(r.get('revoked_at')),
                replacedBy: DbHelper.toUuid(r.get('replaced_by'))
            )
        }
    }

    UUID rotate(
        UUID oldTokenId,
        UUID userId,
        UUID familyId,
        String newTokenHash,
        Instant newExpiresAt,
        String ipAddress,
        String userAgent
    ) {
        return db.withTransaction { Sql sql ->
            GroovyRowResult row = sql.firstRow(
                '''
                INSERT INTO refresh_tokens (user_id, family_id, token_hash, expires_at, ip_address, user_agent)
                VALUES (CAST(? AS uuid), CAST(? AS uuid), ?, ?, ?, ?)
                RETURNING id
                ''',
                [userId.toString(), familyId.toString(), newTokenHash, DbHelper.toTimestamp(newExpiresAt), ipAddress, userAgent]
            )
            UUID newId = DbHelper.toUuid(row.get('id'))
            sql.executeUpdate(
                '''
                UPDATE refresh_tokens
                SET revoked_at = NOW(), replaced_by = CAST(? AS uuid)
                WHERE id = CAST(? AS uuid)
                ''',
                [newId.toString(), oldTokenId.toString()]
            )
            return newId
        }
    }

    void revokeFamily(UUID familyId) {
        db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE refresh_tokens
                SET revoked_at = COALESCE(revoked_at, NOW())
                WHERE family_id = CAST(? AS uuid) AND revoked_at IS NULL
                ''',
                [familyId.toString()]
            )
        }
    }

    void revokeAllForUser(UUID userId) {
        db.withConnection { Sql sql ->
            sql.executeUpdate(
                '''
                UPDATE refresh_tokens
                SET revoked_at = COALESCE(revoked_at, NOW())
                WHERE user_id = CAST(? AS uuid) AND revoked_at IS NULL
                ''',
                [userId.toString()]
            )
        }
    }
}
