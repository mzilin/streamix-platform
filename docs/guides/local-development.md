# Local Development

## Prerequisites

- Git
- Java JDK 21
- Docker Engine
- Docker Compose V2

Use the checked-in Gradle wrappers.

## Repository setup

```bash
git clone https://github.com/mzilin/streamix-platform.git
cd streamix-platform
```

Each application has its own Gradle build. Run application-specific Gradle commands from the corresponding service directory.

## Configuration

From the repository root, copy [`.env.example`](../../.env.example) template to `.env`:

```bash
cp .env.example .env
```

Configure the required development settings as described in the relevant service README. Do not commit `.env` or store production secrets in it.

Set `DD_API_KEY` in `.env` to allow the Datadog Agent to forward local logs, metrics, and traces to Datadog.

## Local infrastructure

From the repository root, start the shared infrastructure:

```bash
docker compose -f local/docker-compose.yml up -d
```

If topics or schemas are missing, check the initializer logs.

```bash
docker compose -f local/docker-compose.yml logs kafka-init schema-registry-init
```

### Networking

Containers on `streamix-net` use the Docker network addresses. Host-run services use the published ports.

| Dependency | From the Docker Network | From the Host |
| --- | --- | --- |
| PostgreSQL | `postgres:5432/streamixdb` | `localhost:5433/streamixdb` |
| Redis | `redis:6379` | `localhost:6379` |
| Kafka | `kafka:29092` | `localhost:9092` |
| Schema Registry | `http://kafka-schema-registry:8081` | `http://localhost:8081` |
| RabbitMQ | `rabbitmq:5672` | `localhost:5672` |
| Eureka | `http://eureka:8761/eureka` | `http://localhost:8761/eureka` |
| OpenTelemetry Collector | `http://otel-collector:4318` | `http://localhost:4318` |

### Stopping infrastructure

Use the same Docker Compose files you started with. Add `--volumes` only to reset local data.

```bash
docker compose -f local/docker-compose.yml down --remove-orphans
```

## Build a service locally

From the repository root, navigate to the service directory. For example, Gateway:

```bash
cd platform/core/gateway
```

### Run the service

Start Gateway with the `dev` profile:

```bash
SPRING_PROFILES_ACTIVE=dev ./gradlew clean bootRun
```

### Run tests and verify the build

Run the service tests and all configured build verification tasks using the `ci` profile:

```bash
SPRING_PROFILES_ACTIVE=ci ./gradlew build --no-daemon
```

This runs the build lifecycle for the selected service, including its tests and packaging tasks.

### Check and apply formatting

Run Spotless from the repository root.

Check Java and Gradle formatting without modifying files:

```bash
./gradlew spotlessCheck
```

Apply the configured formatting rules:

```bash
./gradlew spotlessApply
```
