package repositories

import anorm.*
import anorm.SqlParser.*
import models.RefreshTokenRecord
import play.api.db.Database

import java.time.Instant
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class RefreshTokenRepository @Inject()(db: Database):

  private val parser: RowParser[RefreshTokenRecord] =
    (get[UUID]("id") ~
      get[UUID]("user_id") ~
      get[UUID]("family_id") ~
      get[String]("token_hash") ~
      get[Instant]("expires_at") ~
      get[Option[Instant]]("revoked_at") ~
      get[Option[UUID]]("replaced_by")).map {
      case id ~ uid ~ fid ~ hash ~ exp ~ rev ~ rep =>
        RefreshTokenRecord(id, uid, fid, hash, exp, rev, rep)
    }

  def create(
    userId: UUID,
    familyId: UUID,
    tokenHash: String,
    expiresAt: Instant,
    ipAddress: Option[String],
    userAgent: Option[String]
  ): UUID =
    db.withConnection { implicit conn =>
      SQL"""
        INSERT INTO refresh_tokens (user_id, family_id, token_hash, expires_at, ip_address, user_agent)
        VALUES ($userId::uuid, $familyId::uuid, $tokenHash, $expiresAt, $ipAddress, $userAgent)
        RETURNING id
      """.as(scalar[UUID].single)
    }

  def findByHash(tokenHash: String): Option[RefreshTokenRecord] =
    db.withConnection { implicit conn =>
      SQL"""
        SELECT id, user_id, family_id, token_hash, expires_at, revoked_at, replaced_by
        FROM refresh_tokens
        WHERE token_hash = $tokenHash
      """.as(parser.singleOpt)
    }

  def rotate(
    oldTokenId: UUID,
    userId: UUID,
    familyId: UUID,
    newTokenHash: String,
    newExpiresAt: Instant,
    ipAddress: Option[String],
    userAgent: Option[String]
  ): UUID =
    db.withTransaction { implicit conn =>
      val newId = SQL"""
        INSERT INTO refresh_tokens (user_id, family_id, token_hash, expires_at, ip_address, user_agent)
        VALUES ($userId::uuid, $familyId::uuid, $newTokenHash, $newExpiresAt, $ipAddress, $userAgent)
        RETURNING id
      """.as(scalar[UUID].single)

      SQL"""
        UPDATE refresh_tokens
        SET revoked_at = NOW(), replaced_by = $newId::uuid
        WHERE id = $oldTokenId::uuid
      """.executeUpdate()
      newId
    }

  def revokeFamily(familyId: UUID): Unit =
    db.withConnection { implicit conn =>
      SQL"""
        UPDATE refresh_tokens
        SET revoked_at = COALESCE(revoked_at, NOW())
        WHERE family_id = $familyId::uuid AND revoked_at IS NULL
      """.executeUpdate()
    }

  def revokeAllForUser(userId: UUID): Unit =
    db.withConnection { implicit conn =>
      SQL"""
        UPDATE refresh_tokens
        SET revoked_at = COALESCE(revoked_at, NOW())
        WHERE user_id = $userId::uuid AND revoked_at IS NULL
      """.executeUpdate()
    }
