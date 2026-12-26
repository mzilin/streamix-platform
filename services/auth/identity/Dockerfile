# --- Build stage ---
FROM eclipse-temurin:21-jdk AS build

COPY libraries/ /app/libraries/

WORKDIR /app/services/auth/identity
COPY services/auth/identity/ ./

RUN chmod +x gradlew && ./gradlew bootJar --no-daemon

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine

RUN apk upgrade --no-cache

RUN addgroup -S -g 10001 appgroup && adduser -S -u 10001 -G appgroup appuser

WORKDIR /app
COPY --from=build --chmod=0444 \
    /app/services/auth/identity/build/libs/streamix-auth-identity-*.jar app.jar

USER 10001:10001
EXPOSE 8100

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
