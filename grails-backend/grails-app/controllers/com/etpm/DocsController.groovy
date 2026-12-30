package com.etpm

import com.etpm.config.AppConfig
import com.etpm.controller.BaseApiController
import com.etpm.errors.NotFoundException
import org.springframework.beans.factory.annotation.Autowired

import java.nio.charset.StandardCharsets

class DocsController extends BaseApiController {

    @Autowired AppConfig appConfig

    def openApiSpec() {
        handleApi(request, response) {
            if (!appConfig.enableApiDocs) {
                throw new NotFoundException('API documentation is disabled')
            }
            InputStream stream = DocsController.classLoader.getResourceAsStream('openapi.yaml')
            if (stream == null) {
                throw new NotFoundException('OpenAPI specification not found')
            }
            String content
            try {
                content = stream.getText(StandardCharsets.UTF_8.name())
            } finally {
                stream.close()
            }
            response.status = 200
            response.contentType = 'application/yaml; charset=utf-8'
            response.writer.write(content)
            response.writer.flush()
        }
    }

    def swaggerUi() {
        handleApi(request, response) {
            if (!appConfig.enableApiDocs) {
                throw new NotFoundException('API documentation is disabled')
            }
            String html = '''<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>ETPM API — Swagger UI</title>
  <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css" />
</head>
<body>
  <div id="swagger-ui"></div>
  <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
  <script>
    window.ui = SwaggerUIBundle({ url: '/api/openapi.yaml', dom_id: '#swagger-ui' });
  </script>
</body>
</html>'''
            response.status = 200
            response.contentType = 'text/html; charset=utf-8'
            response.setHeader(
                'Content-Security-Policy',
                "default-src 'self' https://unpkg.com 'unsafe-inline'; img-src 'self' data: https://unpkg.com"
            )
            response.writer.write(html)
            response.writer.flush()
        }
    }
}
