package com.etpm.config

import com.etpm.model.RoleCodes
import com.etpm.model.UserRecord
import com.etpm.model.UserWithRoles
import com.etpm.repository.AuditRepository
import com.etpm.repository.UserRepository
import com.etpm.security.PasswordHasher
import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j
import org.springframework.stereotype.Component

@CompileStatic
@Slf4j
@Component
class BootstrapSeeder {
    private final AppConfig appConfig
    private final UserRepository userRepository
    private final AuditRepository auditRepository
    private final PasswordHasher passwordHasher

    BootstrapSeeder(
        AppConfig appConfig,
        UserRepository userRepository,
        AuditRepository auditRepository,
        PasswordHasher passwordHasher
    ) {
        this.appConfig = appConfig
        this.userRepository = userRepository
        this.auditRepository = auditRepository
        this.passwordHasher = passwordHasher
    }

    void seedIfEnabled() {
        if (!appConfig.bootstrap.enabled) {
            return
        }
        try {
            String email = (appConfig.bootstrap.email ?: '').trim().toLowerCase(Locale.ROOT)
            String pwd = appConfig.bootstrap.password ?: ''
            if (email.isEmpty() || pwd.isEmpty()) {
                return
            }
            UserRecord existing = userRepository.findByEmail(email)
            if (existing != null) {
                log.info("Bootstrap Super Admin already exists ({})", email)
                return
            }
            String hash = passwordHasher.hash(pwd)
            UserWithRoles created = userRepository.createUser(
                email,
                (appConfig.bootstrap.fullName ?: 'System Super Admin').trim(),
                hash,
                [RoleCodes.SUPER_ADMIN],
                null
            )
            auditRepository.record(
                null,
                'SYSTEM_BOOTSTRAP_ADMIN_CREATED',
                'user',
                created.id,
                [email: created.email]
            )
            log.info("Created bootstrap Super Admin account ({})", email)
        } catch (Exception ex) {
            log.warn("Bootstrap seeding skipped/failed: {}", ex.message)
        }
    }
}
