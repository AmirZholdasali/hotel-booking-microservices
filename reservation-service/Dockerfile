# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY gateway/pom.xml gateway/pom.xml
COPY identity-service/pom.xml identity-service/pom.xml
COPY reservation-service/pom.xml reservation-service/pom.xml
COPY common/src common/src
COPY reservation-service/src reservation-service/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl reservation-service -am -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/reservation-service/target/reservation-service-*.jar app.jar
USER app
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]