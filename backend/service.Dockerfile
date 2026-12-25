# syntax=docker/dockerfile:1

FROM maven:3-eclipse-temurin-25 AS build
ARG SERVICE
WORKDIR /build

COPY contracts/pom.xml contracts/pom.xml
COPY contracts/src contracts/src
RUN mvn -B -q -f contracts/pom.xml install -DskipTests

COPY backend/${SERVICE}/pom.xml ${SERVICE}/pom.xml
COPY backend/${SERVICE}/src ${SERVICE}/src
RUN mvn -B -q -f ${SERVICE}/pom.xml package -DskipTests

FROM eclipse-temurin:25-jre
ARG SERVICE
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /build/${SERVICE}/target/${SERVICE}-*.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]