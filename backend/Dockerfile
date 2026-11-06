# Etapa 1: compilar GymFlow
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN mvn -B -ntp -DskipTests package

# Etapa 2: ejecutar la API
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN groupadd --system gymflow && \
    useradd --system --gid gymflow gymflow && \
    (getent group 1000 >/dev/null || groupadd --gid 1000 render-secrets) && \
    usermod -aG 1000 gymflow

COPY --from=builder --chown=gymflow:gymflow \
    /build/target/backend-0.1.0-SNAPSHOT.jar /app/app.jar

USER gymflow

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60.0"

EXPOSE 10000

CMD ["sh", "-c", "exec java -Dserver.port=${PORT:-10000} -Dserver.address=0.0.0.0 -jar /app/app.jar"]
