# Stage 1: Build with Gradle
FROM gradle:8-jdk21-alpine AS build
WORKDIR /build

COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle
COPY gradlew ./
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon || true

COPY src ./src
RUN ./gradlew shadowJar --no-daemon

# Grab the built fat JAR regardless of its exact name
RUN cp $(ls /build/build/libs/*-all.jar 2>/dev/null || ls /build/build/libs/*.jar | grep -v '\-plain\.jar$' | head -n 1) /build/app.jar

# Stage 2: Runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/build/libs/VariColour-MediaServer-*-Release.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
