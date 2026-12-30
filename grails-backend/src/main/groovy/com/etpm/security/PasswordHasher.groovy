package com.etpm.security

import com.etpm.config.AppConfig
import de.mkammerer.argon2.Argon2
import de.mkammerer.argon2.Argon2Factory
import groovy.transform.CompileStatic
import org.springframework.stereotype.Component

@CompileStatic
@Component
class PasswordHasher {
    private final AppConfig appConfig
    private final Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id)

    PasswordHasher(AppConfig appConfig) {
        this.appConfig = appConfig
    }

    String hash(String plainPassword) {
        char[] chars = plainPassword.toCharArray()
        try {
            return argon2.hash(
                appConfig.auth.argon2.iterations,
                appConfig.auth.argon2.memoryKb,
                appConfig.auth.argon2.parallelism,
                chars
            )
        } finally {
            argon2.wipeArray(chars)
        }
    }

    boolean verify(String hash, String plainPassword) {
        if (hash == null || plainPassword == null) {
            return false
        }
        char[] chars = plainPassword.toCharArray()
        try {
            return argon2.verify(hash, chars)
        } finally {
            argon2.wipeArray(chars)
        }
    }
}
