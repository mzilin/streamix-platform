# --- Build stage ---
FROM eclipse-temurin:21-jdk AS build

COPY libraries/ /app/libraries/

WORKDIR /app/services/accounts/session
COPY services/accounts/session/ ./

RUN chmod +x gradlew && ./gradlew bootJar --no-daemon

# --- Runtime stage ---
FROM eclipse-temurin:21-jre-alpine

RUN apk upgrade --no-cache

RUN addgroup -S -g 10001 appgroup && adduser -S -u 10001 -G appgroup appuser

WORKDIR /app
COPY --from=build --chmod=0444 \
    /app/services/accounts/session/build/libs/streamix-accounts-session-*.jar app.jar

USER 10001:10001
EXPOSE 8101

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
