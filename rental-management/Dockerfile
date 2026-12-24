FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd -r -u 1001 app && mkdir -p /data/upload && chown -R app /data
COPY --from=build /src/target/*.jar app.jar
USER app
ENV UPLOAD_DIR=/data/upload/
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
