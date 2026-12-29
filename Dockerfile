# Stage 1: Build the fat JAR with Gradle
FROM gradle:8-jdk21-alpine AS build
WORKDIR /build

# Copy Gradle wrapper & build scripts first (caches dependencies between rebuilds)
COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle
COPY gradlew ./
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon || true

# Copy source code and build the shaded/fat JAR
COPY src ./src
RUN ./gradlew shadowJar --no-daemon

# Stage 2: Lightweight runtime container
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy the built fat JAR from Stage 1
COPY --from=build /build/build/libs/*-all.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
