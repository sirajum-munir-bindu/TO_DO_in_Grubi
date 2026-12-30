package config

import errors.BadRequestException
import play.api.libs.json.{JsError, JsSuccess, JsValue, Reads}

import java.time.LocalDate
import java.util.UUID
import scala.util.Try

object ValidationUtil:
  private val EmailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".r

  def parseJson[T: Reads](body: JsValue): T =
    body.validate[T] match
      case JsSuccess(value, _) => value
      case JsError(errors) =>
        val firstMsg = errors.headOption.map { case (path, errs) =>
          s"${path.toString()}: ${errs.headOption.map(_.message).getOrElse("invalid")}"
        }.getOrElse("Invalid JSON payload")
        throw new BadRequestException(s"Invalid request body: $firstMsg", "VALIDATION_ERROR")

  def parseUuid(raw: String, fieldName: String = "id"): UUID =
    Try(UUID.fromString(raw.trim)).getOrElse(
      throw new BadRequestException(s"Invalid UUID format for $fieldName", "INVALID_UUID")
    )

  def requireNonBlank(value: String, fieldName: String, maxLen: Int): String =
    val trimmed = value.trim
    if trimmed.isEmpty then
      throw new BadRequestException(s"$fieldName is required", "VALIDATION_ERROR")
    if trimmed.length > maxLen then
      throw new BadRequestException(s"$fieldName must not exceed $maxLen characters", "VALIDATION_ERROR")
    trimmed

  def validateEmail(raw: String): String =
    val email = raw.trim.toLowerCase
    if !EmailRegex.matches(email) || email.length > 255 then
      throw new BadRequestException("A valid email address is required", "VALIDATION_ERROR")
    email

  def validatePassword(raw: String, minLength: Int = 10): Unit =
    if raw.length < minLength then
      throw new BadRequestException(s"Password must be at least $minLength characters long", "WEAK_PASSWORD")
    val hasUpper = raw.exists(_.isUpper)
    val hasLower = raw.exists(_.isLower)
    val hasDigit = raw.exists(_.isDigit)
    if !(hasUpper && hasLower && hasDigit) then
      throw new BadRequestException(
        "Password must include uppercase letters, lowercase letters, and at least one digit",
        "WEAK_PASSWORD"
      )

  def validateDateRange(start: Option[LocalDate], end: Option[LocalDate], startLabel: String, endLabel: String): Unit =
    (start, end) match
      case (Some(s), Some(e)) if e.isBefore(s) =>
        throw new BadRequestException(s"$endLabel cannot be earlier than $startLabel", "INVALID_DATE_RANGE")
      case _ => ()

  def clampPagination(page: Int, pageSize: Int): (Int, Int) =
    val safePage = Math.max(1, page)
    val safeSize = Math.min(100, Math.max(1, pageSize))
    (safePage, safeSize)
