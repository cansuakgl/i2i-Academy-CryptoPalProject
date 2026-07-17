FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY backend/demo/.mvn/ .mvn/
COPY backend/demo/mvnw .
COPY backend/demo/pom.xml .
RUN chmod +x mvnw
RUN ./mvnw dependency:go-offline

COPY backend/demo/src ./src
COPY docker/postgres/migrations ../../docker/postgres/migrations
RUN ./mvnw -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
