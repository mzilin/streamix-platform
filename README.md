# Streamix Video Streaming Platform

![Build](https://img.shields.io/github/actions/workflow/status/mzilin/streamix-platform/build.yml?branch=main&event=push&label=Build&logo=github&logoColor=white&style=flat)
![Coverage](https://img.shields.io/codecov/c/github/mzilin/streamix-platform?label=Coverage&logo=codecov&logoColor=white&style=flat)
![Status](https://img.shields.io/badge/status-in_progress-F5C910?label=Status)

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.0-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.1.2-2C6EBE?logo=spring&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.5.1-4B6587?logo=gradle&logoColor=white)

## Introduction

The **Streamix** is a modern, cloud-native solution that leverages a microservices architecture to deliver a scalable and high-performance streaming experience. Designed for flexibility and resilience, it divides key functionalities into dedicated services, including user management, media catalog, streaming, search, recommendations, authentication and more.

## Repository Structure

The Streamix monorepo groups applications, shared libraries, and infrastructure by responsibility. Each application can be built and deployed independently.

| Directory | Responsibility |
|---|---|
| `apps/` | Reserved for frontend applications. |
| `docs/` | Reserved for repository documentation. |
| `gradle/` | Root Gradle wrapper and shared formatting rules. |
| `iac/` | Infrastructure as Code, cloud resource provisioning and third-party infrastructure configuration. |
| `libraries/` | Shared libraries and contracts grouped by responsibility. |
| `platform/` | Independently deployable applications providing shared technical capabilities across the platform. |
| `services/` | Independently deployable applications providing domain-specific business capabilities. |

### Platform Clusters

Gateway and Discovery are under `platform/core/`. The table also includes planned clusters.

| Cluster | Responsibility |
|---|---|
| `core` | API routing, service discovery, runtime configuration and resilience testing. |
| `data` | Event collection, data pipelines, data quality validation and shared data access. |
| `developer` | Developer tooling, service catalogs and self-service provisioning. |
| `messaging` | Event routing, message replay and dead-letter processing. |
| `observability` | Telemetry collection, operational monitoring and anomaly detection. |

### Business Service Clusters

| Cluster | Responsibility |
|---|---|
| `accounts` | User accounts, profiles, watchlists and device management. |
| `analytics` | Business reporting, content performance and user behavior analysis. |
| `auth` | User authentication, credential management and session management. |
| `billing` | Subscriptions, payments, invoicing, refunds and financial reconciliation. |
| `comms` | Notifications, email, SMS and user communication preferences. |
| `discovery` | Content search, indexing, autocomplete and homepage curation. |
| `engagement` | Recommendations, trending content and advertising. |
| `media` | Media catalog, transcoding, content protection and licensing. |
| `streaming` | Playback, viewing history, content delivery and streaming entitlements. |
| `support` | Customer support and ticket management. |

### Architectural Boundaries

- **Applications** deliver the user experience.
- **Business services** deliver domain-specific business capabilities.
- **Platform services** deliver shared technical capabilities.
- **Infrastructure as Code** provisions and configures the underlying environment.
- **Libraries** provide reusable code and shared contracts.

Third-party infrastructure components, such as Kafka, RabbitMQ, databases, Prometheus and Grafana, are provisioned and configured through Infrastructure as Code rather than treated as Streamix platform services.

## Coverage

To refresh the Java Coverage badge, set the `CODECOV_TOKEN` Actions secret and select
**Actions → Codecov → Run workflow** on `main`. The [Codecov workflow](.github/workflows/codecov.yml)
runs the tests with JaCoCo, then uploads the reports together for that commit. The badge reflects
the latest uploaded snapshot. [Coverage exclusions](codecov.yml) apply to the upload.

The regular [Build workflow](.github/workflows/build.yml) runs tests without JaCoCo.

## License

This project is proprietary. All rights reserved. See the [LICENSE](LICENSE) file for details.

## Contact

For any questions about the project, please [contact the project owner](https://www.mariuszilinskas.com/contact).

---

###### © 2024–present Marius Zilinskas. All rights reserved.
