# Multi-stage build for audit-service

FROM maven:3.9.16-eclipse-temurin-25 AS builder

WORKDIR /build

# Copy pom.xml first for better caching
COPY audit-service/pom.xml ./pom.xml

# Download dependencies (will be cached if pom.xml doesn't change)
RUN mvn dependency:go-offline -B

# Copy source code
COPY audit-service/src ./src

# Build the application
RUN mvn clean package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:25-jre

# Install dumb-init for proper signal handling; wget for the healthcheck
# (в eclipse-temurin:25-jre нет ни wget, ни curl)
RUN apt-get update && apt-get install -y dumb-init wget && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Create non-root user
RUN groupadd -r spring && useradd -r -g spring spring
USER spring:spring

# Copy JAR from builder
COPY --from=builder /build/target/*.jar app.jar

# Expose port
EXPOSE 8081

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8081/actuator/health || exit 1

# Use dumb-init to handle signals properly
ENTRYPOINT ["dumb-init", "--"]

# JVM options for production
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

# Run the application. sh -c разворачивает $JAVA_OPTS (exec-форма CMD переменные не подставляет),
# а exec заменяет sh на java — java остаётся прямым потомком dumb-init, сигналы доходят без прослойки.
CMD ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
