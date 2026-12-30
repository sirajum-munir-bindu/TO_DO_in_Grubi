package com.etpm.controller

import com.etpm.errors.BadRequestException
import com.etpm.errors.ErrorResponseHelper
import com.etpm.errors.ForbiddenException
import com.etpm.errors.UnauthorizedException
import com.etpm.security.AuthenticatedPrincipal
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder

@CompileStatic
abstract class BaseApiController {

    @Autowired
    ObjectMapper objectMapper

    protected AuthenticatedPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.context.authentication
        if (auth != null && auth.principal instanceof AuthenticatedPrincipal) {
            return (AuthenticatedPrincipal) auth.principal
        }
        throw new UnauthorizedException('Authentication required')
    }

    protected AuthenticatedPrincipal requirePermission(String permissionCode) {
        AuthenticatedPrincipal p = currentPrincipal()
        if (!p.hasPermission(permissionCode)) {
            throw new ForbiddenException("Missing required permission: ${permissionCode}")
        }
        return p
    }

    protected AuthenticatedPrincipal requireRole(String... allowedRoles) {
        AuthenticatedPrincipal p = currentPrincipal()
        if (!p.hasAnyRole(allowedRoles as List<String>)) {
            throw new ForbiddenException('Your role is not authorized to access this resource')
        }
        return p
    }

    protected String extractClientIp(HttpServletRequest req) {
        String fwd = req.getHeader('X-Forwarded-For')
        if (fwd != null && !fwd.trim().isEmpty()) {
            String first = fwd.split(',')[0].trim()
            if (!first.isEmpty()) return first
        }
        return req.remoteAddr
    }

    protected String extractUserAgent(HttpServletRequest req) {
        return req.getHeader('User-Agent')
    }

    protected <T> T parseJsonBody(HttpServletRequest req, Class<T> type) {
        try {
            String body = req.reader.text
            if (body == null || body.trim().isEmpty()) {
                return type.getDeclaredConstructor().newInstance()
            }
            return objectMapper.readValue(body, type)
        } catch (JsonProcessingException ex) {
            throw new BadRequestException("Invalid request body: ${ex.originalMessage ?: ex.message}", 'VALIDATION_ERROR')
        } catch (Exception ex) {
            throw new BadRequestException('Invalid request body', 'VALIDATION_ERROR')
        }
    }

    protected Boolean parseOptionalBooleanParam(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null
        String norm = raw.trim().toLowerCase(Locale.ROOT)
        if (norm == 'true') return Boolean.TRUE
        if (norm == 'false') return Boolean.FALSE
        throw new BadRequestException("Invalid boolean parameter value: ${raw}", 'VALIDATION_ERROR')
    }

    protected int parseIntParam(String raw, int defaultVal) {
        if (raw == null || raw.trim().isEmpty()) return defaultVal
        try {
            return Integer.parseInt(raw.trim())
        } catch (NumberFormatException ignored) {
            return defaultVal
        }
    }

    protected void writeJson(HttpServletResponse res, int status, Object payload) {
        res.status = status
        res.contentType = MediaType.APPLICATION_JSON_VALUE
        res.characterEncoding = 'UTF-8'
        res.writer.write(objectMapper.writeValueAsString(payload))
        res.writer.flush()
    }

    protected void handleApi(HttpServletRequest req, HttpServletResponse res, Closure<?> action) {
        try {
            action.call()
        } catch (Throwable ex) {
            ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveException(req, ex)
            writeJson(res, resolved.status, resolved.body)
        }
    }
}
