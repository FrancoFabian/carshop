# =======================
# Build Stage (Java 25)
# =======================
FROM eclipse-temurin:25-jdk-alpine AS builder

RUN apk add --no-cache maven

WORKDIR /app

# Cache de dependencias
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

# Build
COPY src ./src
RUN mvn -B -q clean package -DskipTests \
    -Dorg.slf4j.simpleLogger.log.org.apache.maven.cli.transfer.Slf4jMavenTransferListener=warn \
    -Dmaven.compiler.debug=false \
    -Dmaven.compiler.debuglevel=none


# =======================
# Runtime Stage
# =======================
FROM eclipse-temurin:25-jre-alpine

ARG CARSHOP_RELEASE_CHANNEL=stable
ARG CARSHOP_RELEASE_VERSION=dev-local
ARG CARSHOP_RELEASE_COMMIT=workspace
ARG CARSHOP_RELEASE_BUILT_AT=unknown
ARG CARSHOP_RELEASE_SOURCE=docker-image

# Usuario no-root
RUN addgroup -g 1001 -S spring && adduser -u 1001 -S spring -G spring

# Herramientas mínimas
RUN apk add --no-cache curl tzdata && rm -rf /var/cache/apk/*

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

RUN chown spring:spring app.jar && chmod 644 app.jar

USER spring

ENV PORT=8080
ENV CARSHOP_RELEASE_CHANNEL=${CARSHOP_RELEASE_CHANNEL}
ENV CARSHOP_RELEASE_VERSION=${CARSHOP_RELEASE_VERSION}
ENV CARSHOP_RELEASE_COMMIT=${CARSHOP_RELEASE_COMMIT}
ENV CARSHOP_RELEASE_BUILT_AT=${CARSHOP_RELEASE_BUILT_AT}
ENV CARSHOP_RELEASE_SOURCE=${CARSHOP_RELEASE_SOURCE}

EXPOSE 8080

# JVM tuning base para Spring Boot + Java 25
ENV JAVA_OPTS="\
 -Xms64m -Xmx256m \
 -XX:+UseContainerSupport \
 -XX:MaxRAMPercentage=75 \
 -XX:InitialRAMPercentage=25 \
 -XX:MaxMetaspaceSize=256m \
 -XX:+ExitOnOutOfMemoryError \
 -Djava.security.egd=file:/dev/./urandom \
"

HEALTHCHECK --interval=90s --timeout=5s --start-period=45s --retries=2 \
  CMD curl -fsS http://localhost:${PORT:-8082}/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT:-8082} -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod} -jar app.jar"]
