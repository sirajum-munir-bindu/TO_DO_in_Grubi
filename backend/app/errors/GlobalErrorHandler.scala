package errors

import org.postgresql.util.PSQLException
import play.api.Logging
import play.api.http.{HttpErrorHandler, Status}
import play.api.libs.json.{JsObject, Json}
import play.api.mvc.{RequestHeader, Result, Results}

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton
class GlobalErrorHandler @Inject()() extends HttpErrorHandler with Logging:

  private def requestId(request: RequestHeader): String =
    request.headers.get("X-Request-Id").getOrElse(UUID.randomUUID().toString)

  def errorBody(code: String, message: String, reqId: String, details: JsObject = Json.obj()): JsObject =
    Json.obj(
      "error" -> Json.obj(
        "code"      -> code,
        "message"   -> message,
        "details"   -> details,
        "requestId" -> reqId
      )
    )

  override def onClientError(request: RequestHeader, statusCode: Int, message: String): Future[Result] =
    val reqId = requestId(request)
    val (code, safeMsg) = statusCode match
      case Status.NOT_FOUND           => ("NOT_FOUND", s"Endpoint not found: ${request.method} ${request.path}")
      case Status.BAD_REQUEST         => ("BAD_REQUEST", if message.nonEmpty then message else "Invalid request")
      case Status.UNAUTHORIZED        => ("UNAUTHORIZED", "Authentication required")
      case Status.FORBIDDEN           => ("FORBIDDEN", "Access denied")
      case Status.REQUEST_ENTITY_TOO_LARGE => ("PAYLOAD_TOO_LARGE", "Request payload exceeds the allowed limit")
      case Status.TOO_MANY_REQUESTS   => ("RATE_LIMIT_EXCEEDED", "Too many requests")
      case _                          => ("CLIENT_ERROR", if message.nonEmpty then message else "Client error")
    Future.successful(Results.Status(statusCode)(errorBody(code, safeMsg, reqId)))

  override def onServerError(request: RequestHeader, exception: Throwable): Future[Result] =
    val reqId = requestId(request)
    exception match
      case app: AppException =>
        Future.successful(
          Results.Status(app.httpStatus)(errorBody(app.errorCode, app.getMessage, reqId, app.details))
        )
      case psql: PSQLException =>
        val state = Option(psql.getSQLState).getOrElse("")
        state match
          case "23505" =>
            val constraint = Option(psql.getServerErrorMessage).flatMap(m => Option(m.getConstraint)).getOrElse("")
            if constraint == "uq_tasks_one_doing_per_project" then
              Future.successful(
                Results.Conflict(
                  errorBody(
                    "ONE_DOING_TASK_PER_PROJECT",
                    "Another task in this project is already in DOING status. Complete or pause it before starting another task.",
                    reqId
                  )
                )
              )
            else
              Future.successful(
                Results.Conflict(
                  errorBody("UNIQUE_VIOLATION", "A record with the same unique value already exists.", reqId)
                )
              )
          case "23503" =>
            Future.successful(
              Results.Conflict(
                errorBody("FOREIGN_KEY_VIOLATION", "Operation violates a database reference constraint.", reqId)
              )
            )
          case "22P02" =>
            Future.successful(
              Results.BadRequest(
                errorBody("INVALID_IDENTIFIER", "One or more provided identifiers or values have an invalid format.", reqId)
              )
            )
          case _ =>
            logger.error(s"[reqId=$reqId] Unhandled PostgreSQL error (SQLSTATE=$state)", psql)
            Future.successful(
              Results.InternalServerError(errorBody("DATABASE_ERROR", "A database error occurred.", reqId))
            )
      case other =>
        logger.error(s"[reqId=$reqId] Unhandled server error on ${request.method} ${request.path}", other)
        Future.successful(
          Results.InternalServerError(errorBody("INTERNAL_ERROR", "An unexpected internal error occurred.", reqId))
        )
