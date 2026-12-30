package auth

import cache.{CacheKeys, ValkeyCacheService}
import errors.{ForbiddenException, UnauthorizedException}
import models.{AuthenticatedPrincipal, RoleCodes}
import play.api.libs.json.{Format, Json}
import play.api.mvc.*
import repositories.UserRepository

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

final case class CachedAuthState(
  email: String,
  fullName: String,
  isActive: Boolean,
  roles: Set[String],
  permissions: Set[String]
)
object CachedAuthState:
  given Format[CachedAuthState] = Json.format[CachedAuthState]

final class AuthenticatedRequest[A](
  val principal: AuthenticatedPrincipal,
  request: Request[A]
) extends WrappedRequest[A](request)

@Singleton
class AuthAction @Inject()(
  val parser: BodyParsers.Default,
  jwtService: JwtService,
  valkey: ValkeyCacheService,
  userRepo: UserRepository
)(using val executionContext: ExecutionContext)
    extends ActionBuilder[AuthenticatedRequest, AnyContent]:

  private val AuthStateTtlSeconds = 300L

  private def extractBearerToken(request: RequestHeader): String =
    request.headers.get("Authorization") match
      case Some(header) if header.startsWith("Bearer ") =>
        val token = header.substring(7).trim
        if token.nonEmpty then token
        else throw new UnauthorizedException("Missing bearer token")
      case _ =>
        throw new UnauthorizedException("Authorization bearer header is required")

  private def loadAuthState(userId: java.util.UUID): CachedAuthState =
    val cacheKey = CacheKeys.userPermissions(userId)
    valkey.getJson[CachedAuthState](cacheKey).getOrElse {
      val u = userRepo.findWithRolesById(userId).getOrElse(
        throw new UnauthorizedException("Account no longer exists", "ACCOUNT_NOT_FOUND")
      )
      val state = CachedAuthState(u.email, u.fullName, u.isActive, u.roles.toSet, u.permissions)
      valkey.setJson(cacheKey, state, AuthStateTtlSeconds)
      state
    }

  override def invokeBlock[A](
    request: Request[A],
    block: AuthenticatedRequest[A] => Future[Result]
  ): Future[Result] =
    val token  = extractBearerToken(request)
    val claims = jwtService.verifyAccessToken(token)

    if claims.jti.nonEmpty && valkey.getRaw(CacheKeys.revokedJti(claims.jti)).isDefined then
      throw new UnauthorizedException("Token has been revoked", "TOKEN_REVOKED")

    val state = loadAuthState(claims.userId)
    if !state.isActive then
      throw new UnauthorizedException("User account has been deactivated", "ACCOUNT_DEACTIVATED")

    val principal = AuthenticatedPrincipal(
      userId      = claims.userId,
      email       = state.email,
      fullName    = state.fullName,
      roles       = state.roles,
      permissions = state.permissions,
      tokenJti    = claims.jti
    )
    block(new AuthenticatedRequest(principal, request))

  def requirePermission(permissionCode: String): ActionRefiner[AuthenticatedRequest, AuthenticatedRequest] =
    new ActionRefiner[AuthenticatedRequest, AuthenticatedRequest]:
      override protected def executionContext: ExecutionContext = AuthAction.this.executionContext
      override protected def refine[A](request: AuthenticatedRequest[A]): Future[Either[Result, AuthenticatedRequest[A]]] =
        if request.principal.hasPermission(permissionCode) then
          Future.successful(Right(request))
        else
          throw new ForbiddenException(s"Missing required permission: $permissionCode")

  def requireRole(allowedRoles: String*): ActionRefiner[AuthenticatedRequest, AuthenticatedRequest] =
    val allowedSet = allowedRoles.toSet
    new ActionRefiner[AuthenticatedRequest, AuthenticatedRequest]:
      override protected def executionContext: ExecutionContext = AuthAction.this.executionContext
      override protected def refine[A](request: AuthenticatedRequest[A]): Future[Either[Result, AuthenticatedRequest[A]]] =
        val p = request.principal
        if p.roles.contains(RoleCodes.SuperAdmin) || p.roles.intersect(allowedSet).nonEmpty then
          Future.successful(Right(request))
        else
          throw new ForbiddenException("Your role is not authorized to access this resource")
