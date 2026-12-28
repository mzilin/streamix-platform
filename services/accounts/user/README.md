# Streamix User Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-In_Progress-yellow?style=flat"></picture>

User owns account records, contact details, addresses, roles, and account status. Identity handles password verification.

User also owns passwords, email verification tokens, and password reset tokens.

## Responsibilities

- Create accounts through an internal registration RPC keyed by registration ID.
- Manage account details and addresses, and apply administrative role and status changes.
- Apply email verification and deletion requests received through Kafka.

## Interfaces

### REST

Paths below are relative to the service. Gateway mounts them under `/api/v1/users`. Self-service operations use the trusted user ID supplied by Gateway.

| Method | Path | Operation |
| --- | --- | --- |
| GET, PUT | `/` | Read or update personal details |
| PUT | `/email` | Change the email address after Identity verifies the password |
| GET, POST, DELETE | `/addresses` | List, add, or delete all addresses |
| GET, PUT, DELETE | `/addresses/{addressId}` | Read, update, or delete one address |
| GET | `/admin/users` | List users |
| POST, DELETE | `/admin/users/{userId}/role/{userRole}` | Add or remove a role |
| PATCH | `/admin/users/{userId}/activate`, `/admin/users/{userId}/suspend` | Change account status |

The admin controller requires the `ADMIN` role. Changing an email address updates the account immediately. Verification of the replacement address is incomplete.

### gRPC

- [`RegistrationService`](../../../libraries/contracts/grpc/src/main/proto/user/registration_service.proto) exposes `RegisterUser` to Identity.
- [`UserService`](../../../libraries/contracts/grpc/src/main/proto/user/user_service.proto) exposes `GetUser`, `GetAuthDetailsByEmail`, and `GetAuthDetailsByUserId` to Identity and Session.

### Messaging

| Direction | Avro contract | Kafka topic |
| --- | --- | --- |
| Publishes | [`UserRegistered`](../../../libraries/contracts/kafka/src/main/avro/user/UserRegistered.avsc) | `streamix.user.registered` |
| Consumes | [`UserEmailVerified`](../../../libraries/contracts/kafka/src/main/avro/user/UserEmailVerified.avsc) | `streamix.user.email.verified` |
| Consumes | [`UserDeletionRequested`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeletionRequested.avsc) | `streamix.user.deletion.requested` |

## Runtime dependencies

- PostgreSQL for account data and the outbox.
- Kafka and Schema Registry for account events.
- Discovery for registration and RPC resolution.
- Identity's password verification RPC for email changes.

## Configuration

- HTTP port `8110` and gRPC port `9110`.
- Set `GATEWAY_USER_API_KEY`, `IDENTITY_USER_API_KEY`, and `SESSION_USER_API_KEY` for inbound calls and `USER_IDENTITY_API_KEY` for outbound calls to Identity.
- Set `HMAC_KEY` for email lookup and select a field encryption provider. The [dev profile](src/main/resources/application-dev.yml) selects the local provider.

See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/accounts/user/Dockerfile -t streamix-accounts-user:latest .
```
