# syntax=docker/dockerfile:1
#
# One image, one URL: the Angular build is copied into the Spring Boot jar, so the browser loads the
# app and calls the API on the same origin (no CORS, one deployment).
#
#   docker build -t sajjilha .
#   docker run --env-file .env -p 8080:8080 sajjilha

# ---------- 1. Angular ----------
FROM node:22-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npx ng build --configuration production

# ---------- 2. Spring Boot ----------
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app/backend
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /app/frontend/dist/frontend/browser/ ./src/main/resources/static/
RUN mvn -q -B -DskipTests package && cp target/sajjilha-*.jar /app/app.jar

# ---------- 3. Runtime ----------
FROM eclipse-temurin:21-jre-noble
# curl for the health check, Tesseract for reading screenshots
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl tesseract-ocr tesseract-ocr-eng tesseract-ocr-ara \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 10001 --home /app sajjilha
WORKDIR /app
COPY --from=backend /app/app.jar /app/app.jar
USER sajjilha
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS http://localhost:${PORT:-8080}/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
