FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

COPY pom.xml .
COPY shared/kernel/pom.xml shared/kernel/
COPY shared/rate-limit-spring/pom.xml shared/rate-limit-spring/
COPY services/auth-service/pom.xml services/auth-service/
COPY services/auth-service/auth-domain/pom.xml services/auth-service/auth-domain/
COPY services/auth-service/auth-application/pom.xml services/auth-service/auth-application/
COPY services/auth-service/auth-infrastructure/pom.xml services/auth-service/auth-infrastructure/
COPY services/auth-service/auth-bootstrap/pom.xml services/auth-service/auth-bootstrap/
COPY services/flash-sale-service/pom.xml services/flash-sale-service/
COPY services/flash-sale-service/flash-sale-domain/pom.xml services/flash-sale-service/flash-sale-domain/
COPY services/flash-sale-service/flash-sale-application/pom.xml services/flash-sale-service/flash-sale-application/
COPY services/flash-sale-service/flash-sale-infrastructure/pom.xml services/flash-sale-service/flash-sale-infrastructure/
COPY services/flash-sale-service/flash-sale-bootstrap/pom.xml services/flash-sale-service/flash-sale-bootstrap/

RUN mvn dependency:go-offline -pl services/auth-service/auth-bootstrap -am -q

COPY shared/kernel/src shared/kernel/src
COPY shared/rate-limit-spring/src shared/rate-limit-spring/src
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
