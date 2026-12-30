package com.etpm

import com.etpm.config.AppConfig
import com.etpm.errors.UnauthorizedException
import com.etpm.security.JwtService
import com.etpm.security.PasswordHasher
import spock.lang.Specification

class AuthCryptoSpec extends Specification {

    private AppConfig buildTestConfig() {
        AppConfig cfg = new AppConfig()
        cfg.env = 'test'
        cfg.auth.jwtSecret = 'unit_test_jwt_secret_key_that_is_at_least_48_bytes_long_123456'
        cfg.auth.jwtIssuer = 'etpm-test'
        cfg.auth.jwtAudience = 'etpm-test-clients'
        cfg.auth.accessTokenTtlMinutes = 15
        cfg.auth.refreshTokenTtlDays = 7
        cfg.auth.argon2.iterations = 1
        cfg.auth.argon2.memoryKb = 8192
        cfg.auth.argon2.parallelism = 1
        return cfg
    }

    def 'PasswordHasher hashes and verifies matching passwords using argon2id'() {
        given:
        PasswordHasher hasher = new PasswordHasher(buildTestConfig())

        when:
        String hash = hasher.hash('StrongPass!2026')

        then:
        hash.startsWith('$argon2id$')
        hasher.verify(hash, 'StrongPass!2026')
        !hasher.verify(hash, 'WrongPass!2026')
    }

    def 'JwtService generates and verifies a valid access token'() {
        given:
        JwtService jwt = new JwtService(buildTestConfig())
        UUID userId = UUID.randomUUID()

        when:
        JwtService.GeneratedAccessToken generated = jwt.generateAccessToken(userId, 'dev@example.com', 'Dev User', ['EMPLOYEE'])
        JwtService.VerifiedAccessToken verified = jwt.verifyAccessToken(generated.token)

        then:
        generated.expiresInSeconds == 900L
        !generated.jti.isEmpty()
        verified.userId == userId
        verified.email == 'dev@example.com'
        verified.fullName == 'Dev User'
        verified.roles == ['EMPLOYEE'] as Set
        verified.jti == generated.jti
    }

    def 'JwtService rejects tampered tokens'() {
        given:
        JwtService jwt = new JwtService(buildTestConfig())
        JwtService.GeneratedAccessToken generated = jwt.generateAccessToken(UUID.randomUUID(), 'a@b.com', 'A', ['EMPLOYEE'])
        String tampered = generated.token.substring(0, generated.token.length() - 4) + 'xxxx'

        when:
        jwt.verifyAccessToken(tampered)

        then:
        thrown(UnauthorizedException)
    }

    def 'JwtService generates unique opaque refresh tokens with deterministic sha256 hashes'() {
        given:
        JwtService jwt = new JwtService(buildTestConfig())

        when:
        String t1 = jwt.generateOpaqueRefreshToken()
        String t2 = jwt.generateOpaqueRefreshToken()

        then:
        t1 != t2
        jwt.sha256Hex(t1) == jwt.sha256Hex(t1)
        jwt.sha256Hex(t1).length() == 64
    }
}
