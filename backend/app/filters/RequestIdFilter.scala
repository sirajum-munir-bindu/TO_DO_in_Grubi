package filters

import org.apache.pekko.stream.Materializer
import play.api.mvc.{Filter, RequestHeader, Result}

import java.util.UUID
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class RequestIdFilter @Inject()(val mat: Materializer)(using ec: ExecutionContext) extends Filter:
  private val HeaderName = "X-Request-Id"

  override def apply(nextFilter: RequestHeader => Future[Result])(requestHeader: RequestHeader): Future[Result] =
    val reqId = requestHeader.headers.get(HeaderName).filter(_.trim.nonEmpty).getOrElse(UUID.randomUUID().toString)
    val updated = requestHeader.withHeaders(requestHeader.headers.replace(HeaderName -> reqId))
    nextFilter(updated).map(_.withHeaders(HeaderName -> reqId))
