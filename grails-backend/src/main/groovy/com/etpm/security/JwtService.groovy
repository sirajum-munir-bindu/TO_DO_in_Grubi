package com.etpm.security

import com.etpm.config.AppConfig
import com.etpm.errors.UnauthorizedException
import groovy.transform.CompileStatic
import io.jsonwebtoken.Claims
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component

import javax.crypto.SecretKey
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant

@CompileStatic
@Component
class JwtService {
    private final AppConfig appConfig
    private final SecretKey signingKey
    private final SecureRandom secureRandom = new SecureRandom()

    JwtService(AppConfig appConfig) {
        this.appConfig = appConfig
        byte[] raw = appConfig.auth.jwtSecret.getBytes(StandardCharsets.UTF_8)
        byte[] keyBytes = raw.length >= 32 ? raw : MessageDigest.getInstance('SHA-256').digest(raw)
        this.signingKey = Keys.hmacShaKeyFor(keyBytes)
    }

    long getAccessTokenTtlSeconds() {
        return appConfig.auth.accessTokenTtl.seconds
    }

    GeneratedAccessToken generateAccessToken(UUID userId, String email, String fullName, List<String> roles) {
        Instant now = Instant.now()
        Instant exp = now.plusSeconds(accessTokenTtlSeconds)
        String jti = UUID.randomUUID().toString()
        String token = Jwts.builder()
            .id(jti)
            .issuer(appConfig.auth.jwtIssuer)
            .audience().add(appConfig.auth.jwtAudience).and()
            .subject(userId.toString())
            .claim('email', email)
            .claim('name', fullName)
            .claim('roles', new ArrayList<String>(roles))
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .signWith(signingKey)
            .compact()
        return new GeneratedAccessToken(token, jti, accessTokenTtlSeconds)
    }

    VerifiedAccessToken verifyAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(appConfig.auth.jwtIssuer)
                .requireAudience(appConfig.auth.jwtAudience)
                .build()
                .parseSignedClaims(token)
                .payload

            UUID userId = UUID.fromString(claims.getSubject())
            String email = claims.get('email', String) ?: ''
            String fullName = claims.get('name', String) ?: ''
            String jti = claims.getId() ?: ''
            Instant exp = claims.getExpiration().toInstant()
            Object rawRoles = claims.get('roles')
            Set<String> roles = new LinkedHashSet<>()
            if (rawRoles instanceof Collection) {
                ((Collection<?>) rawRoles).each { Object r ->
                    if (r != null) roles.add(r.toString())
                }
            }
            return new VerifiedAccessToken(userId, email, fullName, roles, jti, exp)
        } catch (JwtException | IllegalArgumentException ignored) {
            throw new UnauthorizedException('Invalid or expired access token', 'INVALID_TOKEN')
        }
    }

    String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[48]
        secureRandom.nextBytes(bytes)
        return Base64.urlEncoder.withoutPadding().encodeToString(bytes)
    }

    String sha256Hex(String raw) {
        byte[] digest = MessageDigest.getInstance('SHA-256').digest(raw.getBytes(StandardCharsets.UTF_8))
        StringBuilder sb = new StringBuilder(digest.length * 2)
        for (byte b : digest) {
            sb.append(String.format('%02x', b & 0xff))
        }
        return sb.toString()
    }

    @CompileStatic
    static class GeneratedAccessToken {
        final String token
        final String jti
        final long expiresInSeconds

        GeneratedAccessToken(String token, String jti, long expiresInSeconds) {
            this.token = token
            this.jti = jti
            this.expiresInSeconds = expiresInSeconds
        }
    }

    @CompileStatic
    static class VerifiedAccessToken {
        final UUID userId
        final String email
        final String fullName
        final Set<String> roles
        final String jti
        final Instant expiresAt

        VerifiedAccessToken(UUID userId, String email, String fullName, Set<String> roles, String jti, Instant expiresAt) {
            this.userId = userId
            this.email = email
            this.fullName = fullName
            this.roles = roles
            this.jti = jti
            this.expiresAt = expiresAt
        }
    }
}
