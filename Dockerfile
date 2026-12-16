# syntax=docker/dockerfile:1

# --- Build stage: compile and package the jar (tests run separately with ./mvnw test) ---
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests

# --- Runtime stage: only the JRE and the jar ---
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S pulsedesk && adduser -S -G pulsedesk pulsedesk
WORKDIR /app
COPY --from=build /app/target/pulsedesk-*.jar app.jar
USER pulsedesk

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
