package com.etpm

import com.etpm.config.AppConfig
import com.etpm.controller.BaseApiController
import com.etpm.dto.ApiEnvelope
import com.etpm.dto.LoginRequest
import com.etpm.security.JwtService
import com.etpm.service.AuthService
import jakarta.servlet.http.Cookie
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseCookie

class AuthController extends BaseApiController {
    private static final String REFRESH_COOKIE_NAME = 'etpm_refresh_token'

    @Autowired AuthService authService
    @Autowired AppConfig appConfig
    @Autowired JwtService jwtService

    def login() {
        handleApi(request, response) {
            LoginRequest req = parseJsonBody(request, LoginRequest)
            String ip = extractClientIp(request)
            String ua = extractUserAgent(request)
            AuthService.LoginOutcome outcome = authService.login(req.email, req.password, ip, ua)
            addRefreshCookie(outcome.refreshTokenRaw)
            writeJson(response, 200, ApiEnvelope.ok(outcome.response))
        }
    }

    def refresh() {
        handleApi(request, response) {
            String rawRefresh = extractRefreshCookie()
            String ip = extractClientIp(request)
            String ua = extractUserAgent(request)
            AuthService.LoginOutcome outcome = authService.refresh(rawRefresh, ip, ua)
            addRefreshCookie(outcome.refreshTokenRaw)
            writeJson(response, 200, ApiEnvelope.ok(outcome.response))
        }
    }

    def logout() {
        handleApi(request, response) {
            String rawRefresh = extractRefreshCookie()
            String ip = extractClientIp(request)
            String ua = extractUserAgent(request)

            String jti = null
            UUID actorId = null
            String authHeader = request.getHeader('Authorization')
            if (authHeader != null && authHeader.startsWith('Bearer ')) {
                try {
                    JwtService.VerifiedAccessToken claims = jwtService.verifyAccessToken(authHeader.substring(7).trim())
                    jti = claims.jti
                    actorId = claims.userId
                } catch (Exception ignored) {
                }
            }

            authService.logout(rawRefresh, jti, actorId, ip, ua)
            clearRefreshCookie()
            writeJson(response, 200, [data: [loggedOut: true]])
        }
    }

    def me() {
        handleApi(request, response) {
            UUID userId = currentPrincipal().userId
            writeJson(response, 200, ApiEnvelope.ok(ApiEnvelope.userDto(authService.currentUser(userId))))
        }
    }

    private String extractRefreshCookie() {
        Cookie[] cookies = request.cookies
        if (cookies == null) return null
        return cookies.find { Cookie c -> c.name == REFRESH_COOKIE_NAME }?.value
    }

    private void addRefreshCookie(String rawToken) {
        long maxAge = ((long) appConfig.auth.refreshTokenTtlDays) * 24L * 3600L
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawToken)
            .path('/api/auth')
            .maxAge(maxAge)
            .httpOnly(true)
            .secure(appConfig.auth.cookieSecure)
            .sameSite('Strict')
            .build()
        response.addHeader('Set-Cookie', cookie.toString())
    }

    private void clearRefreshCookie() {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, '')
            .path('/api/auth')
            .maxAge(0L)
            .httpOnly(true)
            .secure(appConfig.auth.cookieSecure)
            .sameSite('Strict')
            .build()
        response.addHeader('Set-Cookie', cookie.toString())
    }
}
