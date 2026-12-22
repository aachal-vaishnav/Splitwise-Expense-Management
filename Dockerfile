# Docker = a recipe that builds and runs your app the same way on any machine.
# Stage 1: build React into plain HTML, CSS and JS
FROM node:22-alpine AS ui
WORKDIR /ui
COPY frontend/ .
RUN npm install && npm run build

# Stage 2: build the Java jar. Spring serves files in resources/static,
# so one server hosts both frontend and backend (no CORS problems).
FROM maven:3.9-eclipse-temurin-17 AS app
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY --from=ui /ui/dist ./src/main/resources/static
RUN mvn -q package

# Stage 3: a small image that only runs the jar
FROM eclipse-temurin:17-jre
COPY --from=app /app/target/*.jar app.jar
CMD ["java", "-jar", "app.jar"]
