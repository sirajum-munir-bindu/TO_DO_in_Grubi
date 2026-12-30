package controllers

import config.AppConfig
import errors.NotFoundException
import play.api.Environment
import play.api.mvc.{AbstractController, ControllerComponents}

import javax.inject.{Inject, Singleton}
import scala.io.Source

@Singleton
class DocsController @Inject()(
  cc: ControllerComponents,
  appConfig: AppConfig,
  env: Environment
) extends AbstractController(cc):

  def openApiSpec = Action {
    if !appConfig.enableApiDocs then throw new NotFoundException("API documentation is disabled")
    env.resourceAsStream("openapi.yaml") match
      case Some(stream) =>
        val content = try Source.fromInputStream(stream, "UTF-8").mkString finally stream.close()
        Ok(content).as("application/yaml; charset=utf-8")
      case None =>
        throw new NotFoundException("OpenAPI specification not found")
  }

  def swaggerUi = Action {
    if !appConfig.enableApiDocs then throw new NotFoundException("API documentation is disabled")
    val html =
      """<!doctype html>
        |<html lang="en">
        |<head>
        |  <meta charset="utf-8" />
        |  <meta name="viewport" content="width=device-width, initial-scale=1" />
        |  <title>ETPM API — Swagger UI</title>
        |  <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css" />
        |</head>
        |<body>
        |  <div id="swagger-ui"></div>
        |  <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
        |  <script>
        |    window.ui = SwaggerUIBundle({ url: '/api/openapi.yaml', dom_id: '#swagger-ui' });
        |  </script>
        |</body>
        |</html>""".stripMargin
    Ok(html).as("text/html; charset=utf-8").withHeaders(
      "Content-Security-Policy" -> "default-src 'self' https://unpkg.com 'unsafe-inline'; img-src 'self' data: https://unpkg.com"
    )
  }
