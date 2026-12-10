# =============================================
# Stage 1: Build - Compile Java application
# =============================================
FROM maven:3.10.0-eclipse-temurin-26-alpine AS builder

WORKDIR /build

# Copy POM files first for dependency caching
COPY pom.xml pom.xml
COPY backend-api/pom.xml backend-api/pom.xml

# Warm the dependency layer. `|| true` keeps a transient Central blip from
# failing the layer, but a failed parent-POM resolve can leave *.lastUpdated
# markers — the package step must use -U so it re-fetches (seen on #1859).
RUN mvn dependency:go-offline -B -q -U || true

# Copy source code
COPY backend-api/src backend-api/src

# Build the application (skip tests). -U forces update past cached resolve failures.
RUN mvn package -pl backend-api -am -DskipTests -B -q -U

# =============================================
# Stage 2: Runtime - Minimal JRE image
# =============================================
FROM eclipse-temurin:26.0.2.1_1-jre-alpine AS runner

# Apply Alpine security fixes published after the pinned base (CI Trivy gate, #1971)
# and install wget for the healthcheck
RUN apk upgrade --no-cache && apk add --no-cache wget

WORKDIR /app

# Create non-root user for security
RUN addgroup -g 1000 -S notary && \
    adduser -u 1000 -S notary -G notary

# Copy jar from builder
COPY --from=builder /build/backend-api/target/*.jar app.jar

# Change ownership to non-root user
RUN chown -R notary:notary /app

# Switch to non-root user
USER notary

# 1 GiB container. Serial GC at 30% of that limit used less RSS than G1 at 70%
# and still passed the k6 smoke (#2549). 20% dropped login responses.
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=30.0 -XX:InitialRAMPercentage=10.0 -XX:MaxMetaspaceSize=192m -XX:ReservedCodeCacheSize=64m -Xms64m -XX:+UseSerialGC"

# Health check using Spring Boot Actuator (lighter than Swagger)
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
