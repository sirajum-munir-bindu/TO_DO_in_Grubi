package errors

import play.api.http.Status
import play.api.libs.json.{JsObject, Json}

sealed abstract class AppException(
  val httpStatus: Int,
  val errorCode: String,
  override val getMessage: String,
  val details: JsObject = Json.obj()
) extends RuntimeException(getMessage)

final class BadRequestException(message: String, code: String = "BAD_REQUEST", details: JsObject = Json.obj())
    extends AppException(Status.BAD_REQUEST, code, message, details)

final class UnauthorizedException(message: String = "Authentication required", code: String = "UNAUTHORIZED")
    extends AppException(Status.UNAUTHORIZED, code, message)

final class ForbiddenException(message: String = "You do not have permission to perform this action", code: String = "FORBIDDEN")
    extends AppException(Status.FORBIDDEN, code, message)

final class NotFoundException(message: String, code: String = "NOT_FOUND")
    extends AppException(Status.NOT_FOUND, code, message)

final class ConflictException(message: String, code: String = "CONFLICT", details: JsObject = Json.obj())
    extends AppException(Status.CONFLICT, code, message, details)

final class TooManyRequestsException(message: String = "Too many requests. Please try again later.")
    extends AppException(Status.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED", message)
