FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

COPY pom.xml .
COPY services/auth-service/pom.xml services/auth-service/
COPY services/auth-service/auth-domain/pom.xml services/auth-service/auth-domain/
COPY services/auth-service/auth-application/pom.xml services/auth-service/auth-application/
COPY services/auth-service/auth-infrastructure/pom.xml services/auth-service/auth-infrastructure/
COPY services/auth-service/auth-bootstrap/pom.xml services/auth-service/auth-bootstrap/

RUN mvn dependency:go-offline -pl services/auth-service/auth-bootstrap -am -q

COPY services/auth-service/auth-domain/src services/auth-service/auth-domain/src
COPY services/auth-service/auth-application/src services/auth-service/auth-application/src
COPY services/auth-service/auth-infrastructure/src services/auth-service/auth-infrastructure/src
COPY services/auth-service/auth-bootstrap/src services/auth-service/auth-bootstrap/src

RUN mvn package -DskipTests -pl services/auth-service/auth-bootstrap -am -q

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /app/services/auth-service/auth-bootstrap/target/auth-bootstrap-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
