# Streamix User Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-In_Progress-yellow?style=flat"></picture>

User owns account records, passwords, email verification and password reset tokens, addresses, roles, and account status.

## Responsibilities

- Register accounts, verify email addresses, authenticate users, and manage passwords.
- Manage account details and addresses, and apply administrative role and status changes.
- Process account deletion requests asynchronously.

## Interfaces

### REST

Registration, email verification and deletion are available through `/api/v1/accounts`. Login and password operations
are available through `/api/v1/auth`. Gateway mounts the paths below under `/api/v1/users`. Self-service operations use
the trusted user ID supplied by Gateway.

| Method | Path | Operation |
| --- | --- | --- |
| GET, PUT | `/` | Read or update personal details |
| PUT | `/email` | Verify the password locally, change the email address, and send a verification link |
| GET, POST, DELETE | `/addresses` | List, add, or delete all addresses |
| GET, PUT, DELETE | `/addresses/{addressId}` | Read, update, or delete one address |
| GET | `/admin/users` | List users |
| POST, DELETE | `/admin/users/{userId}/role/{userRole}` | Add or remove a role |
| PATCH | `/admin/users/{userId}/activate`, `/admin/users/{userId}/suspend` | Change account status |

The admin controller requires the `ADMIN` role. A replacement email takes effect immediately and starts unverified.

### gRPC

- [`UserService`](../../../libraries/contracts/grpc/src/main/proto/user/user_service.proto) exposes
  `GetAuthDetailsByUserId` for Session to look up the account during token refresh.
- User calls Session's [`TokenService`](../../../libraries/contracts/grpc/src/main/proto/auth/token_service.proto) to
  issue tokens after login.

### Messaging

| Direction | Avro contract | Kafka topic |
| --- | --- | --- |
| Publishes | [`UserRegistered`](../../../libraries/contracts/kafka/src/main/avro/user/UserRegistered.avsc) | `streamix.user.registered` |
| Publishes and consumes | [`UserDeletionRequested`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeletionRequested.avsc) | `streamix.user.deletion.requested` |
| Publishes | [`UserDeleted`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeleted.avsc) | `streamix.user.deleted` |

## Runtime dependencies

- PostgreSQL for account data and the outbox.
- Kafka and Schema Registry for account events.
- RabbitMQ for verification, welcome, and password reset email requests.
- Eureka for registering the `accounts-user` service instance and discovering Session's gRPC endpoint.
- Session for token issuance.

## Configuration

- HTTP port `8110` and gRPC port `9110`.
- Set `GATEWAY_USER_API_KEY` and `SESSION_USER_API_KEY` for inbound calls and `USER_SESSION_API_KEY` for outbound
  calls to Session.
- Set `HMAC_KEY` for email lookup and select a field encryption provider. The [dev profile](src/main/resources/application-dev.yml) selects the local provider.

See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/accounts/user/Dockerfile -t streamix-accounts-user:latest .
```
