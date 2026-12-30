import auth.{JwtService, PasswordHasher}
import config.AppConfig
import errors.UnauthorizedException
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.Configuration

import java.util.UUID

class AuthCryptoSpec extends AnyWordSpec with Matchers:

  private val testConfig = new AppConfig(
    Configuration.from(
      Map(
        "app.env" -> "test",
        "app.auth.jwtSecret" -> "unit_test_jwt_secret_key_that_is_at_least_48_bytes_long_123456",
        "app.auth.jwtIssuer" -> "etpm-test",
        "app.auth.jwtAudience" -> "etpm-test-clients",
        "app.auth.accessTokenTtlMinutes" -> 15,
        "app.auth.refreshTokenTtlDays" -> 7,
        "app.auth.argon2.iterations" -> 1,
        "app.auth.argon2.memoryKb" -> 8192,
        "app.auth.argon2.parallelism" -> 1
      )
    )
  )

  "PasswordHasher (Argon2id)" should {
    val hasher = new PasswordHasher(testConfig)

    "hash and verify matching passwords using argon2id" in {
      val hash = hasher.hash("StrongPass!2026")
      hash should startWith("$argon2id$")
      hasher.verify(hash, "StrongPass!2026") shouldBe true
      hasher.verify(hash, "WrongPass!2026") shouldBe false
    }
  }

  "JwtService" should {
    val jwt = new JwtService(testConfig)

    "generate and verify a valid access token" in {
      val userId = UUID.randomUUID()
      val (token, jti, ttl) = jwt.generateAccessToken(userId, "dev@example.com", "Dev User", Seq("EMPLOYEE"))
      ttl shouldBe 900L
      jti should not be empty

      val verified = jwt.verifyAccessToken(token)
      verified.userId shouldBe userId
      verified.email shouldBe "dev@example.com"
      verified.roles shouldBe Set("EMPLOYEE")
      verified.jti shouldBe jti
    }

    "reject tampered tokens" in {
      val (token, _, _) = jwt.generateAccessToken(UUID.randomUUID(), "a@b.com", "A", Seq("EMPLOYEE"))
      val tampered = token.dropRight(4) + "xxxx"
      an[UnauthorizedException] should be thrownBy jwt.verifyAccessToken(tampered)
    }

    "generate unique opaque refresh tokens with deterministic sha256 hashes" in {
      val t1 = jwt.generateOpaqueRefreshToken()
      val t2 = jwt.generateOpaqueRefreshToken()
      t1 should not equal t2
      jwt.sha256Hex(t1) shouldBe jwt.sha256Hex(t1)
      jwt.sha256Hex(t1).length shouldBe 64
    }
  }
