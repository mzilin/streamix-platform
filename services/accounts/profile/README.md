# Streamix Profile Service

<picture><img alt="Status" src="https://img.shields.io/badge/Status-Complete-brightgreen?style=flat"></picture>

Profile owns user profiles and the shared avatar catalog.

## Responsibilities

- Manage each user's profiles, including profile names, avatar selections, and the kids profile flag.
- Manage avatar metadata and images in Amazon S3.
- Delete a user's profiles when a user deletion event arrives.

## Interfaces

### REST

Paths below are relative to the service. Gateway mounts them under `/api/v1/profiles`. Profile CRUD uses the trusted user ID supplied by Gateway. Avatar administration requires the `ADMIN` role.

| Method | Path | Operation | Success status |
| --- | --- | --- | --- |
| POST | `/` | Create a profile | 201 |
| GET | `/` | List the user's profiles | 200 |
| GET | `/{profileId}` | Get a profile | 200 |
| PUT | `/{profileId}` | Update a profile | 200 |
| DELETE | `/{profileId}` | Delete a profile | 204 |
| DELETE | `/` | Delete all profiles for the user | 204 |
| GET | `/avatars` | List available avatars | 200 |
| POST | `/admin/avatars` | Create an avatar | 201 |
| PUT | `/admin/avatars/{avatarId}` | Update an avatar | 200 |
| DELETE | `/admin/avatars/{avatarId}` | Delete an avatar | 204 |

Avatar create and update accept multipart parts `avatarName` and `file`. The file is optional on update.

### Messaging

Consumes [`UserDeleted`](../../../libraries/contracts/kafka/src/main/avro/user/UserDeleted.avsc) from `streamix.user.deleted` to remove the user's profiles.

## Runtime dependencies

- PostgreSQL for profiles and avatar metadata.
- Amazon S3 for avatar images.
- Kafka and Schema Registry for user deletion events.
- Discovery for registration.

## Configuration

- HTTP port `8111`.
- Set `GATEWAY_PROFILE_API_KEY` to match Gateway. Supply `AWS_ACCESS_KEY` and `AWS_SECRET_KEY` for S3.
- Set `aws.s3.region` and `aws.s3.avatar-bucket-name` for the target bucket.

See [`application.yml`](src/main/resources/application.yml) for the full configuration.

## Local development

See the [local development guide](../../../docs/guides/local-development.md).

### Build a Docker image

From the repository root:

```bash
docker build -f services/accounts/profile/Dockerfile -t streamix-accounts-profile:latest .
```
