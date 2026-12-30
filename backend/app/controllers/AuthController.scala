package controllers

import auth.{AuthAction, JwtService}
import config.{AppConfig, DatabaseExecutionContext, ValidationUtil}
import dtos.{ApiEnvelope, LoginRequest}
import dtos.AuthTokenResponse.given
import dtos.JsonFormats.given
import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents, Cookie, DiscardingCookie, RequestHeader}
import services.AuthService

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.concurrent.Future
import scala.util.Try

@Singleton
class AuthController @Inject()(
  cc: ControllerComponents,
  authService: AuthService,
  authAction: AuthAction,
  appConfig: AppConfig,
  jwtService: JwtService,
  dbEc: DatabaseExecutionContext
) extends AbstractController(cc):

  private val RefreshCookieName = "etpm_refresh_token"

  private def buildRefreshCookie(rawToken: String): Cookie =
    Cookie(
      name     = RefreshCookieName,
      value    = rawToken,
      maxAge   = Some(appConfig.auth.refreshTokenTtlDays * 24 * 3600),
      path     = "/api/auth",
      httpOnly = true,
      secure   = appConfig.auth.cookieSecure,
      sameSite = Some(Cookie.SameSite.Strict)
    )

  private def clearRefreshCookie: DiscardingCookie =
    DiscardingCookie(
      name     = RefreshCookieName,
      path     = "/api/auth",
      secure   = appConfig.auth.cookieSecure
    )

  private def clientIp(request: RequestHeader): String =
    request.headers.get("X-Forwarded-For").flatMap(_.split(",").headOption).map(_.trim).getOrElse(request.remoteAddress)

  def login = Action.async(parse.json) { request =>
    val req = ValidationUtil.parseJson[LoginRequest](request.body)
    val ip  = clientIp(request)
    val ua  = request.headers.get("User-Agent")
    Future {
      val outcome = authService.login(req.email, req.password, ip, ua)
      Ok(ApiEnvelope.ok(outcome.response)).withCookies(buildRefreshCookie(outcome.refreshTokenRaw))
    }(dbEc)
  }

  def refresh = Action.async { request =>
    val rawRefresh = request.cookies.get(RefreshCookieName).map(_.value)
    val ip         = clientIp(request)
    val ua         = request.headers.get("User-Agent")
    Future {
      val outcome = authService.refresh(rawRefresh, ip, ua)
      Ok(ApiEnvelope.ok(outcome.response)).withCookies(buildRefreshCookie(outcome.refreshTokenRaw))
    }(dbEc)
  }

  def logout = Action.async { request =>
    val rawRefresh = request.cookies.get(RefreshCookieName).map(_.value)
    val ip         = clientIp(request)
    val ua         = request.headers.get("User-Agent")
    val tokenInfo: (Option[String], Option[UUID]) = request.headers.get("Authorization")
      .filter(_.startsWith("Bearer "))
      .flatMap(h => Try(jwtService.verifyAccessToken(h.substring(7).trim)).toOption)
      .map(c => (Some(c.jti), Some(c.userId)))
      .getOrElse((None, None))

    Future {
      authService.logout(rawRefresh, tokenInfo._1, tokenInfo._2, ip, ua)
      Ok(Json.obj("data" -> Json.obj("loggedOut" -> true))).discardingCookies(clearRefreshCookie)
    }(dbEc)
  }

  def me = authAction.async { request =>
    val userId = request.principal.userId
    Future {
      Ok(ApiEnvelope.ok(authService.currentUser(userId)))
    }(dbEc)
  }
