package com.etpm.config

import groovy.transform.CompileStatic
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component

import java.time.Duration

@CompileStatic
@Component
@ConfigurationProperties(prefix = 'app')
class AppConfig {
    String env = 'development'
    boolean enableApiDocs = true
    String corsAllowedOrigins = 'http://localhost:8080,http://localhost:4200'
    AuthProperties auth = new AuthProperties()
    ValkeyProperties valkey = new ValkeyProperties()
    BootstrapProperties bootstrap = new BootstrapProperties()

    List<String> getCorsOriginsList() {
        return (corsAllowedOrigins ?: '')
            .split(',')
            .collect { String s -> s.trim() }
            .findAll { String s -> !s.isEmpty() }
    }

    @CompileStatic
    static class AuthProperties {
        String jwtSecret = 'dev_only_replace_this_with_a_long_random_jwt_signing_secret_key_0001'
        String jwtIssuer = 'employee-task-mgmt'
        String jwtAudience = 'employee-task-mgmt-clients'
        int accessTokenTtlMinutes = 15
        int refreshTokenTtlDays = 7
        boolean cookieSecure = false
        int rateLimitPerMinute = 15
        Argon2Properties argon2 = new Argon2Properties()

        Duration getAccessTokenTtl() {
            return Duration.ofMinutes(accessTokenTtlMinutes)
        }
    }

    @CompileStatic
    static class Argon2Properties {
        int iterations = 3
        int memoryKb = 65536
        int parallelism = 2
    }

    @CompileStatic
    static class ValkeyProperties {
        boolean enabled = true
        String uri = 'redis://localhost:6379/0'
        long commandTimeoutMs = 150L
    }

    @CompileStatic
    static class BootstrapProperties {
        boolean enabled = false
        String email = 'superadmin@company.local'
        String fullName = 'System Super Admin'
        String password = ''
    }
}
