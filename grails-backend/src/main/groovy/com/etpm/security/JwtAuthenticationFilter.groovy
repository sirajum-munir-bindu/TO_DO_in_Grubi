package com.etpm.security

import com.etpm.cache.CacheKeys
import com.etpm.cache.ValkeyCacheService
import com.etpm.errors.ErrorResponseHelper
import com.etpm.errors.UnauthorizedException
import com.etpm.model.UserWithRoles
import com.etpm.repository.UserRepository
import com.fasterxml.jackson.databind.ObjectMapper
import groovy.transform.CompileStatic
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

@CompileStatic
class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final long AUTH_STATE_TTL_SECONDS = 300L
    private static final Set<String> PUBLIC_PATHS = [
        '/health/live',
        '/health/ready',
        '/api/openapi.yaml',
        '/api/docs',
        '/api/auth/login',
        '/api/auth/refresh',
        '/api/auth/logout',
        '/error'
    ] as Set<String>

    private final JwtService jwtService
    private final ValkeyCacheService valkey
    private final UserRepository userRepository
    private final ObjectMapper objectMapper

    JwtAuthenticationFilter(
        JwtService jwtService,
        ValkeyCacheService valkey,
        UserRepository userRepository,
        ObjectMapper objectMapper
    ) {
        this.jwtService = jwtService
        this.valkey = valkey
        this.userRepository = userRepository
        this.objectMapper = objectMapper
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.requestURI
        return 'OPTIONS'.equalsIgnoreCase(request.method) || PUBLIC_PATHS.contains(path)
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String header = request.getHeader('Authorization')
            if (header == null || !header.startsWith('Bearer ')) {
                throw new UnauthorizedException('Authorization bearer header is required')
            }
            String token = header.substring(7).trim()
            if (token.isEmpty()) {
                throw new UnauthorizedException('Missing bearer token')
            }

            JwtService.VerifiedAccessToken claims = jwtService.verifyAccessToken(token)
            if (!claims.jti.isEmpty() && valkey.getRaw(CacheKeys.revokedJti(claims.jti)) != null) {
                throw new UnauthorizedException('Token has been revoked', 'TOKEN_REVOKED')
            }

            CachedAuthState state = loadAuthState(claims.userId)
            if (!state.isActive) {
                throw new UnauthorizedException('User account has been deactivated', 'ACCOUNT_DEACTIVATED')
            }

            AuthenticatedPrincipal principal = new AuthenticatedPrincipal(
                claims.userId,
                state.email,
                state.fullName,
                state.roles,
                state.permissions,
                claims.jti
            )

            List<GrantedAuthority> authorities = []
            state.roles.each { String r -> authorities.add(new SimpleGrantedAuthority("ROLE_${r}".toString())) }
            state.permissions.each { String p -> authorities.add(new SimpleGrantedAuthority(p)) }

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities)
            SecurityContextHolder.context.authentication = authentication

            filterChain.doFilter(request, response)
        } catch (UnauthorizedException ex) {
            SecurityContextHolder.clearContext()
            writeError(request, response, ex)
        }
    }

    private CachedAuthState loadAuthState(UUID userId) {
        String cacheKey = CacheKeys.userPermissions(userId)
        CachedAuthState cached = valkey.getJson(cacheKey, CachedAuthState)
        if (cached != null) {
            return cached
        }
        UserWithRoles user = userRepository.findWithRolesById(userId)
        if (user == null) {
            throw new UnauthorizedException('Account no longer exists', 'ACCOUNT_NOT_FOUND')
        }
        CachedAuthState state = new CachedAuthState(
            user.email,
            user.fullName,
            user.isActive,
            new LinkedHashSet<String>(user.roles),
            user.permissions
        )
        valkey.setJson(cacheKey, state, AUTH_STATE_TTL_SECONDS)
        return state
    }

    private void writeError(HttpServletRequest request, HttpServletResponse response, UnauthorizedException ex) {
        ErrorResponseHelper.ResolvedError resolved = ErrorResponseHelper.resolveException(request, ex)
        response.status = resolved.status
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        response.characterEncoding = 'UTF-8'
        response.writer.write(objectMapper.writeValueAsString(resolved.body))
    }
}
