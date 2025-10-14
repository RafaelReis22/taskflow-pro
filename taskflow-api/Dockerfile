# ==================== BUILD STAGE ====================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy Maven wrapper and POM first (leverage layer cache)
COPY .mvn/ .mvn/
COPY mvnw pom.xml checkstyle.xml spotbugs-exclude.xml ./

# Download dependencies (cached layer if pom.xml unchanged)
RUN ./mvnw dependency:go-offline -B -q

# Copy source and build (skip tests — tests run in CI before docker build)
COPY src ./src
RUN ./mvnw package -DskipTests -B -q \
    && mv target/taskflow-api-*.jar target/app.jar

# ==================== RUNTIME STAGE ====================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Security: non-root user
RUN addgroup -S taskflow && adduser -S taskflow -G taskflow

WORKDIR /app

# Copy JAR from builder
COPY --from=builder /build/target/app.jar app.jar

# Keys directory (mounted as secret in production — never baked into image)
RUN mkdir -p /app/keys && chown -R taskflow:taskflow /app

USER taskflow

# JVM tuning for containers
ENV JAVA_OPTS="\
    -XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:+UseZGC \
    -XX:+ZGenerational \
    -Djava.security.egd=file:/dev/./urandom \
    -Dspring.profiles.active=prod"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
