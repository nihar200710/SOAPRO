
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

ARG SERVICE

COPY . .

RUN mvn -B -f "$SERVICE/pom.xml" -DskipTests package && \
    cp "$SERVICE"/target/*.jar /app/service.jar

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/service.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
