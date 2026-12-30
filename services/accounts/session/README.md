# Streamix Session Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-In_Progress-yellow?style=flat"></picture>

Session issues access and refresh tokens and manages refresh-token state.

## Responsibilities

- Issue token pairs for successful sign-in.
- Rotate refresh tokens and look up current account information during refresh.
- Remove refresh-token state and clear authentication cookies on logout.

## Interfaces

### REST

Gateway mounts Session under `/api/v1/sessions`.

| Method | Service path | Operation |
| --- | --- | --- |
| POST | `/token` | Rotate tokens using the `vsp_refresh` cookie and replace authentication cookies |
| POST | `/logout` | Sign out the user identified by the trusted user header and clear authentication cookies |

### gRPC

- [`TokenService`](../../../libraries/contracts/grpc/src/main/proto/auth/token_service.proto) exposes `IssueTokens` to
  `accounts-user` for login.
- Session calls [`UserService.GetAuthDetailsByUserId`](../../../libraries/contracts/grpc/src/main/proto/user/user_service.proto)
  to look up the account during token refresh.

## Runtime dependencies

- Redis for active and used refresh-token state.
- Eureka for registering the `accounts-session` service instance and discovering User's gRPC endpoint.
- User for account information during refresh.

## Configuration

- HTTP port `8101` and gRPC port `9101`.
- Set `ACCESS_TOKEN_SECRET` and `REFRESH_TOKEN_SECRET` to Base64-encoded signing keys. The access-token key must match Gateway's.
- Set `GATEWAY_SESSION_API_KEY` and `USER_SESSION_API_KEY` for inbound calls and `SESSION_USER_API_KEY` for outbound
  calls to User.

See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/accounts/session/Dockerfile -t streamix-accounts-session:latest .
```
