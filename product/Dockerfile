FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY product/pom.xml product/pom.xml
COPY gateway/pom.xml gateway/pom.xml

RUN mvn dependency:go-offline -q

COPY common/src common/src
COPY product/src product/src
COPY gateway/src gateway/src

RUN mvn clean package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/product/target/product-*-fat.jar app.jar

EXPOSE 9090

ENTRYPOINT ["java", "-jar", "app.jar", \
  "-conf", "/app/config/config.json"]
