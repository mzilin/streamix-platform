# Streamix Discovery Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-Complete-brightgreen?style=flat"></picture>

Discovery runs the Eureka registry used by Streamix services to locate running instances.

## Responsibilities

- Accept service registrations and renewals.
- Serve instance addresses and metadata used by clients for routing and load balancing.

## Interfaces

- `/eureka/` serves the Eureka registration and lookup API.
- `/actuator/health` and `/actuator/info` expose operational information.

## Configuration

Discovery runs standalone on HTTP port `8761`. See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

Use the default Spring profile. See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f platform/core/discovery/Dockerfile -t streamix-core-discovery:latest .
```
