package auth

import config.AppConfig
import de.mkammerer.argon2.{Argon2, Argon2Factory}

import javax.inject.{Inject, Singleton}

@Singleton
class PasswordHasher @Inject()(appConfig: AppConfig):
  private val argon2: Argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id)

  def hash(plainPassword: String): String =
    val chars = plainPassword.toCharArray
    try
      argon2.hash(
        appConfig.auth.argon2Iterations,
        appConfig.auth.argon2MemoryKb,
        appConfig.auth.argon2Parallelism,
        chars
      )
    finally
      argon2.wipeArray(chars)

  def verify(hash: String, plainPassword: String): Boolean =
    val chars = plainPassword.toCharArray
    try
      argon2.verify(hash, chars)
    finally
      argon2.wipeArray(chars)
