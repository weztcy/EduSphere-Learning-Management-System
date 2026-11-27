FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY .mvn .mvn
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -s .mvn/settings.xml -B package -DskipTests
FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd -m app
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
RUN mkdir -p /app/data/files && chown -R app:app /app
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
