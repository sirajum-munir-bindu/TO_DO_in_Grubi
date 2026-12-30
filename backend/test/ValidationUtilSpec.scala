import config.ValidationUtil
import errors.BadRequestException
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.time.LocalDate

class ValidationUtilSpec extends AnyWordSpec with Matchers:

  "ValidationUtil" should {
    "normalize valid emails and reject malformed ones" in {
      ValidationUtil.validateEmail("  Alice@Company.COM ") shouldBe "alice@company.com"
      an[BadRequestException] should be thrownBy ValidationUtil.validateEmail("not-an-email")
    }

    "enforce password complexity policy" in {
      noException should be thrownBy ValidationUtil.validatePassword("ValidPass123!")
      an[BadRequestException] should be thrownBy ValidationUtil.validatePassword("short1A")
      an[BadRequestException] should be thrownBy ValidationUtil.validatePassword("alllowercase123")
      an[BadRequestException] should be thrownBy ValidationUtil.validatePassword("NoDigitsAtAll!")
    }

    "validate date ranges properly" in {
      val d1 = LocalDate.of(2026, 1, 10)
      val d2 = LocalDate.of(2026, 1, 20)
      noException should be thrownBy ValidationUtil.validateDateRange(Some(d1), Some(d2), "startDate", "endDate")
      an[BadRequestException] should be thrownBy ValidationUtil.validateDateRange(Some(d2), Some(d1), "startDate", "endDate")
    }

    "clamp pagination safely" in {
      ValidationUtil.clampPagination(0, 500) shouldBe (1, 100)
      ValidationUtil.clampPagination(2, 0) shouldBe (2, 1)
    }
  }
