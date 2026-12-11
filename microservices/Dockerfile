# Multi-stage Dockerfile for any NovaHire AI Java 21 Spring Boot microservice
# Build from microservices/ directory:
#   docker build --build-arg SERVICE_NAME=job-service -t novahire/job-service .

FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace

ARG SERVICE_NAME
COPY pom.xml .
COPY common-events/pom.xml common-events/pom.xml
COPY config-server/pom.xml config-server/pom.xml
COPY discovery-server/pom.xml discovery-server/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY user-service/pom.xml user-service/pom.xml
COPY job-service/pom.xml job-service/pom.xml
COPY application-service/pom.xml application-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml
COPY ai-service/pom.xml ai-service/pom.xml

COPY common-events/src common-events/src
COPY ${SERVICE_NAME}/src ${SERVICE_NAME}/src

RUN mvn -pl common-events,${SERVICE_NAME} -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ARG SERVICE_NAME
COPY --from=builder /workspace/${SERVICE_NAME}/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
