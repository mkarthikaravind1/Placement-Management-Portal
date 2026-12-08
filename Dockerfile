# syntax=docker/dockerfile:1

# ---- Stage 1: build the jar with Maven (tests run in CI, not here) ----
FROM maven:3.9-eclipse-temurin-26 AS build
WORKDIR /build
# Dependencies first, so this layer is reused until pom.xml changes
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package \
    && cp target/portal-*.jar /build/app.jar

# ---- Stage 2: run it on a Java 26 JRE as a non-root user ----
FROM eclipse-temurin:26-jre
RUN groupadd --system portal && useradd --system --gid portal --home-dir /app portal
WORKDIR /app
COPY --from=build /build/app.jar app.jar
# Resume uploads; docker-compose.yml mounts a volume here
RUN mkdir -p /app/uploads && chown -R portal:portal /app
USER portal
# Settings come from src/main/resources/application-docker.properties + environment variables.
# The git-ignored application.properties is never copied into the image (.dockerignore).
ENV SPRING_PROFILES_ACTIVE=docker
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
