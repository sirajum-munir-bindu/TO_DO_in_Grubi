# Employee Task & Project Management API — Groovy + Grails 7

Migrated backend built with **Groovy 4.0.33**, **Apache Grails 7.2.5**, **Spring Boot 3.5.16**, **Spring Security 6**, **GORM (Hibernate 5 Jakarta)**, **PostgreSQL 17**, **Valkey 8**, and **Spock 2.3**.

Preserves 100% API, authentication, RBAC, password-hash (Argon2id), cookie, and database compatibility with the original Scala Play backend in `../backend/` (kept untouched for side-by-side verification).

## Requirements

- Java 21 (minimum Java 17)
- PostgreSQL 17 (existing schema created via `../backend/conf/evolutions/default/1.sql..4.sql`)
- Valkey / Redis 8 (optional — degrades gracefully to PostgreSQL + in-memory rate limiting)

## Structure

```
grails-backend/
├── grails-app/
│   ├── conf/
│   │   ├── application.yml
│   │   ├── logback.xml
│   │   └── spring/resources.groovy
│   ├── controllers/com/etpm/
│   │   ├── UrlMappings.groovy
│   │   ├── AuthController.groovy
│   │   ├── UserController.groovy
│   │   ├── RoleController.groovy
│   │   ├── ProjectController.groovy
│   │   ├── TaskController.groovy
│   │   ├── DashboardController.groovy
│   │   ├── SystemController.groovy
│   │   ├── HealthController.groovy
│   │   ├── DocsController.groovy
│   │   └── ErrorController.groovy
│   ├── domain/com/etpm/domain/        # 13 GORM domain classes (dbCreate: none)
│   ├── init/com/etpm/                 # Application.groovy, BootStrap.groovy
│   └── services/com/etpm/service/     # Business logic services
├── src/
│   ├── main/
│   │   ├── groovy/com/etpm/
│   │   │   ├── cache/                 # ValkeyCacheService, CacheKeys
│   │   │   ├── config/                # AppConfig, JsonConfig, ValidationUtil, BootstrapSeeder
│   │   │   ├── controller/            # BaseApiController
│   │   │   ├── dto/                   # ApiEnvelope, RequestDtos
│   │   │   ├── errors/                # AppExceptions, ErrorResponseHelper
│   │   │   ├── model/                 # Enums, RoleCodes, Permissions, Record DTOs
│   │   │   ├── repository/            # Native PostgreSQL SQL + TransactionTemplate repositories
│   │   │   └── security/              # PasswordHasher, JwtService, RateLimiter, SecurityConfig, filters
│   │   └── resources/openapi.yaml     # OpenAPI 3.1 specification (all 46 endpoints)
│   └── test/groovy/com/etpm/          # Spock unit & PostgreSQL integration tests
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradlew
├── Dockerfile
└── .env.example
```

## Database Safety

- `hibernate.hbm2ddl.auto: none` and `dataSource.dbCreate: none` are enforced in all environments.
- No destructive migrations or DDL statements are generated or executed at startup.
- Critical PostgreSQL features preserved:
  - Partial unique index `uq_tasks_one_doing_per_project`
  - Pessimistic row locking (`SELECT ... FROM projects WHERE id = ? FOR UPDATE` and `tasks ... FOR UPDATE`)
  - `JSONB` metadata updates in `audit_logs`
  - `set_updated_at()` triggers and `pgcrypto` UUID defaults

## Running Locally

```bash
cd grails-backend
cp .env.example .env
# Edit .env with your PostgreSQL & Valkey settings
./gradlew bootRun
```

The API listens on `http://localhost:9000` (drop-in match for `frontend/proxy.conf.json` and `infra/coraza/Caddyfile`).

- Swagger UI: `http://localhost:9000/api/docs`
- OpenAPI YAML: `http://localhost:9000/api/openapi.yaml`
- Liveness: `http://localhost:9000/health/live`
- Readiness: `http://localhost:9000/health/ready`

## Running with Docker Compose (Side-by-Side Override)

```bash
docker compose -f docker-compose.yml -f docker-compose.grails.yml up --build backend
```

## Running Tests

Unit tests:
```bash
./gradlew test
```

Live PostgreSQL integration & concurrency tests (run against a test database initialized with `1.sql..4.sql`):
```bash
TEST_DATABASE_URL=jdbc:postgresql://localhost:5432/task_mgmt_test \
TEST_DATABASE_USER=task_mgmt_user \
TEST_DATABASE_PASSWORD=your_test_password \
./gradlew test
```

## Security Architecture Note

Uses **Spring Security 6** (`spring-boot-starter-security`, the underlying security stack of Grails 7) directly instead of the opinionated form-login `grails-spring-security` plugin defaults, so existing Argon2id hashes (`de.mkammerer:argon2-jvm:2.12`), JJWT HS* tokens (`io.jsonwebtoken:jjwt-*:0.13.0`), `HttpOnly` rotating refresh cookies (`etpm_refresh_token`), Valkey JTI revocation, and existing dynamic `roles`/`permissions` tables work unchanged.
