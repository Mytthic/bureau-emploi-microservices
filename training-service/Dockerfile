# Step 1: build the jar with Maven. Nothing to install on the computer, not even Java.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# The cache keeps the downloaded libraries for the next builds, shared by all the services.
# The tests are not run here: run them with "mvnw test".
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -q -B package -DskipTests

# Step 2: the final image has only Java and the jar, without Maven and the source code.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
