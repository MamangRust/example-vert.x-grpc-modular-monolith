# ---- Build Stage ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy all poms first for layer caching
COPY pom.xml .
COPY common/pom.xml common/pom.xml
COPY product/pom.xml product/pom.xml
COPY gateway/pom.xml gateway/pom.xml

# Download dependencies
RUN mvn dependency:go-offline -q

# Copy sources
COPY common/src common/src
COPY product/src product/src
COPY gateway/src gateway/src

# Build
RUN mvn clean package -DskipTests -q

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/gateway/target/gateway-*-fat.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar", \
  "-conf", "/app/config/config.json"]
