# Stage 1: Build Play distribution with sbt
FROM sbtscala/scala-sbt:eclipse-temurin-21_1.x AS builder
WORKDIR /build

# Copy build metadata first to leverage Docker layer caching
COPY project/build.properties project/plugins.sbt ./project/
COPY build.sbt ./
RUN sbt -batch update

# Copy sources and package
COPY conf ./conf
COPY app ./app
RUN sbt -batch stage

# Stage 2: Minimal runtime image
FROM eclipse-temurin:21-jre AS runtime
RUN groupadd -r etpm && useradd -r -g etpm etpm

WORKDIR /app
COPY --from=builder --chown=etpm:etpm /build/target/universal/stage/ ./

USER etpm
EXPOSE 9000

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"
ENTRYPOINT ["sh", "-c", "exec ./bin/employee-task-mgmt-api -Dplay.server.pidfile.path=/dev/null -Dhttp.port=9000 $JAVA_OPTS"]
