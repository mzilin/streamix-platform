# Streamix Gateway Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-Complete-brightgreen?style=flat"></picture>

Gateway is the client-facing HTTP entry point for Streamix.

## Responsibilities

- Route requests to backend instances discovered through Eureka.
- Validate the access-token cookie on protected routes and forward trusted user context and destination-specific service credentials.
- Apply CORS and method-specific public access rules.

## Interfaces

- `GET /` redirects to the configured frontend.
- `/api/v1/{route}/...` forwards the path after the route prefix to the destination.

### Route configuration

[Gateway routes](src/main/resources/gateway-routes.yml) define `app.routes` entries with a `path` and a `service` catalog enum. For example, `path: profiles` and `service: ACCOUNTS_PROFILE` map `/api/v1/profiles/avatars` to `/avatars` on `accounts-profile`. The same file defines `app.security` path matchers.

## Runtime dependencies

- Discovery for the service registry.
- A registered backend instance for each route exercised.

## Configuration

- HTTP port `8080`.
- Set `ACCESS_TOKEN_SECRET` to match Session. Supply a `GATEWAY_*_API_KEY` for every configured route at startup. Each key must match the destination's `inbound-keys.core-gateway`.

See [`application.yml`](src/main/resources/application.yml) for the full configuration and API key mappings.

## Local development

The bundled route list includes destinations outside this checkout. For a smaller local setup, override `app.routes` with the destinations you intend to run and provide their keys. See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f platform/core/gateway/Dockerfile -t streamix-core-gateway:latest .
```
