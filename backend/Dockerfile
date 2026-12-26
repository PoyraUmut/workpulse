FROM maven:3.9.11-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src
COPY mvnw .
COPY .mvn .mvn

RUN chmod +x mvnw
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 10001 workpulse \
    && useradd --system --uid 10001 --gid workpulse --home-dir /app --shell /usr/sbin/nologin workpulse

COPY --from=build --chown=workpulse:workpulse /app/target/backend-0.0.1-SNAPSHOT.jar app.jar

USER workpulse

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 CMD curl --fail --silent http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","app.jar"]
