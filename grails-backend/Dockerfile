# Stage 1: Build Grails 7 executable JAR with Gradle Wrapper
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build

COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon

COPY grails-app ./grails-app
COPY src ./src
RUN ./gradlew bootJar -x test --no-daemon

# Stage 2: Minimal runtime image
FROM eclipse-temurin:21-jre AS runtime
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && groupadd -r etpm && useradd -r -g etpm etpm

WORKDIR /app
COPY --from=builder --chown=etpm:etpm /build/build/libs/employee-task-mgmt-grails-api.jar ./app.jar

USER etpm
EXPOSE 9000

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
    CMD curl -fsS http://localhost:9000/health/live || exit 1

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
