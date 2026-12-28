# Streamix Email Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-Complete-brightgreen?style=flat"></picture>

Email consumes transactional email requests, renders HTML templates, and submits messages to Amazon SES.

## Responsibilities

- Render account verification, welcome, and password reset emails.
- Record SES submission outcomes in PostgreSQL.

## Interfaces

### RabbitMQ

Email listens on `streamix.platform-emails` by default. Identity publishes to exchange `streamix` with routing key `platform-emails.routing-key`. Provision the queue and binding in RabbitMQ.

Each JSON contract includes `userId`, `firstName`, and `email`. The name, address, and any token arrive encrypted.

| Contract | Additional field | Template |
| --- | --- | --- |
| [`VerificationEmailRequested`](../../../libraries/contracts/rabbitmq/src/main/java/com/mariuszilinskas/streamix/contracts/rabbitmq/email/VerificationEmailRequested.java) | `verificationToken` | [`verifyAccount.html`](src/main/resources/templates/verifyAccount.html) |
| [`WelcomeEmailRequested`](../../../libraries/contracts/rabbitmq/src/main/java/com/mariuszilinskas/streamix/contracts/rabbitmq/email/WelcomeEmailRequested.java) | — | [`welcome.html`](src/main/resources/templates/welcome.html) |
| [`PasswordResetEmailRequested`](../../../libraries/contracts/rabbitmq/src/main/java/com/mariuszilinskas/streamix/contracts/rabbitmq/email/PasswordResetEmailRequested.java) | `resetToken` | [`resetPassword.html`](src/main/resources/templates/resetPassword.html) |

Templates share [`base.html`](src/main/resources/templates/base.html). Verification and reset links target the frontend. Identity sets their lifetimes to 24 hours and 15 minutes, respectively.

### HTTP

The HTTP listener exposes Actuator endpoints for health, application information, and metrics.

## Runtime dependencies

- RabbitMQ for incoming requests.
- PostgreSQL for the email submission log.
- Amazon SES for sending email.
- Discovery for registration.

## Configuration

- HTTP port `8160`.
- Supply `AWS_ACCESS_KEY` and `AWS_SECRET_KEY`. Set `FROM_EMAIL` to a sender verified in the `aws.ses.region` you use.
- Set `email.frontend-base-url` for email links and use a field encryption provider compatible with Identity's ciphertext. The [dev profile](src/main/resources/application-dev.yml) uses local field encryption and skips SES submission.

See [`application.yml`](src/main/resources/application.yml) for the full configuration, including the RabbitMQ queue override.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/comms/email/Dockerfile -t streamix-comms-email:latest .
```
