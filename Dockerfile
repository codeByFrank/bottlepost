# Stage 1: build the frontend
FROM node:22-alpine AS frontend
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --ignore-scripts
COPY frontend/ ./
RUN npm run build

# Stage 2: build the backend, with the frontend inside
FROM eclipse-temurin:25-jdk AS backend
WORKDIR /app/backend
COPY backend/ ./
COPY --from=frontend /app/frontend/dist/ src/main/resources/static/
RUN chmod +x mvnw && ./mvnw -B package -DskipTests

# Stage 3: run the application
FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home bottlepost
WORKDIR /app
COPY --from=backend /app/backend/target/*.jar app.jar
USER bottlepost
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]