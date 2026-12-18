FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && mkdir /photos && chown 10001:10001 /photos
WORKDIR /app
COPY --from=build /build/target/agriconnect-*.jar /app/api.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod IMAGE_DIR=/photos
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s CMD curl -fsS http://localhost:8080/api/v1/health || exit 1
ENTRYPOINT ["java","-XX:MaxRAMPercentage=65","-jar","/app/api.jar"]
