# Streamix Identity Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-In_Progress-yellow?style=flat"></picture>

Identity owns passwords, email verification tokens, and password reset tokens. It coordinates registration with User and sign-in with Session.

## Responsibilities

- Orchestrate registration and confirm email verification.
- Verify passwords for sign-in and account operations.
- Handle password recovery, resets, authenticated password changes, and account deletion requests.

## Interfaces

### REST

| Method | Gateway path | Operation |
| --- | --- | --- |
| POST | `/api/v1/auth/login` | Sign in and set authentication cookies |
| PUT | `/api/v1/auth/passwords/recovery-requests` | Request a password reset email |
| PUT | `/api/v1/auth/passwords/resets` | Reset a password using a reset token |
| PUT | `/api/v1/auth/passwords` | Change the signed-in user's password |
| POST | `/api/v1/accounts` | Register an account |
| GET | `/api/v1/accounts/verification/{token}` | Confirm an email address |
| DELETE | `/api/v1/accounts` | Request asynchronous account deletion |

### gRPC

[`PasswordService`](../../../libraries/contracts/grpc/src/main/proto/auth/password_service.proto) exposes `VerifyPassword` to User.

### Messaging

| Direction | Avro contract | Kafka topic |
| --- | --- | --- |
| Publishes | [`UserEmailVerified`](../../../libraries/contracts/kafka/src/main/avro/user/UserEmailVerified.avsc) | `streamix.user.email.verified` |
| Publishes | [`UserDeletionRequested`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeletionRequested.avsc) | `streamix.user.deletion.requested` |
| Consumes | [`UserDeleted`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeleted.avsc) | `streamix.user.deleted` |

Queues verification, welcome, and password reset requests via the RabbitMQ outbox for the [Email Service](../../comms/email/).

## Runtime dependencies

- PostgreSQL for identity data and the outbox.
- Kafka and Schema Registry for account lifecycle events.
- RabbitMQ for email requests.
- Discovery for registration and RPC resolution.
- User for registration and account lookup, and Session for token issuance.

## Configuration

- HTTP port `8100` and gRPC port `9100`.
- Set `GATEWAY_IDENTITY_API_KEY` and `USER_IDENTITY_API_KEY` for inbound calls and `IDENTITY_USER_API_KEY` and `IDENTITY_SESSION_API_KEY` for outbound calls.
- Set `HMAC_KEY` for registration lookup and select a field encryption provider. The [dev profile](src/main/resources/application-dev.yml) selects the local provider.

See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/auth/identity/Dockerfile -t streamix-auth-identity:latest .
```
