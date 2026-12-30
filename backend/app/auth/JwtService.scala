package auth

import config.AppConfig
import errors.UnauthorizedException
import io.jsonwebtoken.{Claims, JwtException, Jwts}
import io.jsonwebtoken.security.Keys

import java.nio.charset.StandardCharsets
import java.security.{MessageDigest, SecureRandom}
import java.time.Instant
import java.util.{Base64, Date, UUID}
import javax.crypto.SecretKey
import javax.inject.{Inject, Singleton}
import scala.jdk.CollectionConverters.*
import scala.util.Try

final case class VerifiedAccessToken(
  userId: UUID,
  email: String,
  fullName: String,
  roles: Set[String],
  jti: String,
  expiresAt: Instant
)

@Singleton
class JwtService @Inject()(appConfig: AppConfig):
  private val secretBytes: Array[Byte] =
    val raw = appConfig.auth.jwtSecret.getBytes(StandardCharsets.UTF_8)
    if raw.length >= 32 then raw
    else MessageDigest.getInstance("SHA-256").digest(raw)

  private val signingKey: SecretKey = Keys.hmacShaKeyFor(secretBytes)
  private val secureRandom = new SecureRandom()

  def accessTokenTtlSeconds: Long = appConfig.auth.accessTokenTtl.toSeconds

  def generateAccessToken(
    userId: UUID,
    email: String,
    fullName: String,
    roles: Seq[String]
  ): (String, String, Long) =
    val now   = Instant.now()
    val exp   = now.plusSeconds(accessTokenTtlSeconds)
    val jti   = UUID.randomUUID().toString
    val token = Jwts.builder()
      .id(jti)
      .issuer(appConfig.auth.jwtIssuer)
      .audience().add(appConfig.auth.jwtAudience).and()
      .subject(userId.toString)
      .claim("email", email)
      .claim("name", fullName)
      .claim("roles", roles.asJava)
      .issuedAt(Date.from(now))
      .expiration(Date.from(exp))
      .signWith(signingKey)
      .compact()
    (token, jti, accessTokenTtlSeconds)

  def verifyAccessToken(token: String): VerifiedAccessToken =
    Try {
      val claims: Claims = Jwts.parser()
        .verifyWith(signingKey)
        .requireIssuer(appConfig.auth.jwtIssuer)
        .requireAudience(appConfig.auth.jwtAudience)
        .build()
        .parseSignedClaims(token)
        .getPayload

      val userId   = UUID.fromString(claims.getSubject)
      val email    = Option(claims.get("email", classOf[String])).getOrElse("")
      val fullName = Option(claims.get("name", classOf[String])).getOrElse("")
      val jti      = Option(claims.getId).getOrElse("")
      val exp      = claims.getExpiration.toInstant
      val rawRoles = claims.get("roles", classOf[java.util.List[?]])
      val roles    = Option(rawRoles).map(_.asScala.map(_.toString).toSet).getOrElse(Set.empty)

      VerifiedAccessToken(userId, email, fullName, roles, jti, exp)
    }.recover {
      case _: JwtException | _: IllegalArgumentException =>
        throw new UnauthorizedException("Invalid or expired access token", "INVALID_TOKEN")
    }.get

  def generateOpaqueRefreshToken(): String =
    val bytes = new Array[Byte](48)
    secureRandom.nextBytes(bytes)
    Base64.getUrlEncoder.withoutPadding().encodeToString(bytes)

  def sha256Hex(raw: String): String =
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8))
    digest.map("%02x".format(_)).mkString
