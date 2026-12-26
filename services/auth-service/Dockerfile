# syntax=docker/dockerfile:1
# Build from repository root:
#   docker build -f services/auth-service/Dockerfile -t pulsewatch/auth-service:local .

FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /workspace

COPY gradlew gradlew.bat gradle.properties settings.gradle.kts ./
COPY gradle gradle
COPY buildSrc buildSrc
COPY services/auth-service/build.gradle.kts services/auth-service/build.gradle.kts
COPY services/monitor-service/build.gradle.kts services/monitor-service/build.gradle.kts
COPY services/incident-service/build.gradle.kts services/incident-service/build.gradle.kts
COPY services/auth-service/src services/auth-service/src

RUN chmod +x gradlew \
    && ./gradlew :services:auth-service:bootJar --no-daemon -x test \
    && java -Djarmode=tools -jar services/auth-service/build/libs/*.jar extract --layers --launcher --destination /workspace/extracted

FROM eclipse-temurin:25-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S pulsewatch && adduser -S -G pulsewatch pulsewatch

COPY --from=builder --chown=pulsewatch:pulsewatch /workspace/extracted/dependencies/ ./
COPY --from=builder --chown=pulsewatch:pulsewatch /workspace/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=pulsewatch:pulsewatch /workspace/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=pulsewatch:pulsewatch /workspace/extracted/application/ ./

USER pulsewatch
EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "org.springframework.boot.loader.launch.JarLauncher"]
