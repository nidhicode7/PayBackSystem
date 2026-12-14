# ============================================================
# Backend Dockerfile — Multi-stage build for Spring Boot
# ============================================================

# ---------- Stage 1: Build ----------
FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /app

# Copy Maven wrapper and POM first (layer caching for dependencies)
COPY mvnw mvnw
COPY .mvn .mvn
COPY pom.xml pom.xml

# Make wrapper executable and download dependencies (cached unless pom changes)
RUN chmod +x mvnw && ./mvnw dependency:resolve -q -B

# Copy source code and build the fat JAR (skip tests for faster builds)
COPY src src
RUN ./mvnw package -DskipTests -q -B && \
    mv target/*.jar target/app.jar

# ---------- Stage 2: Runtime ----------
FROM eclipse-temurin:17-jre-jammy

# Install curl for container health checks
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

RUN groupadd --system appgroup && useradd --system --gid appgroup appuser

WORKDIR /app

# Copy the built JAR from the builder stage
COPY --from=builder /app/target/app.jar app.jar

# Create directory for receipt uploads
RUN mkdir -p /app/receipts && chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

# Use exec form so JVM is PID 1 and receives SIGTERM directly from Docker/Rancher.
# This enables Spring Boot's graceful shutdown (drains in-flight requests before exit).
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Dserver.shutdown=graceful", \
    "-Dspring.lifecycle.timeout-per-shutdown-phase=15s", \
    "-jar", "app.jar"]
