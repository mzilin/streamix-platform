# Streamix Video Streaming Platform

[![Build](https://img.shields.io/github/actions/workflow/status/mzilin/streamix-platform/build.yml?branch=main&event=push&label=Build&logo=github&logoColor=white&style=flat)](https://github.com/mzilin/streamix-platform/actions/workflows/build.yml)
[![Coverage](https://img.shields.io/codecov/c/github/mzilin/streamix-platform/main?label=Coverage&logo=codecov&logoColor=white&style=flat)](https://codecov.io/gh/mzilin/streamix-platform)
![Status](https://img.shields.io/badge/Status-In_Progress-F5C910?style=flat)

Streamix is a cloud-native, distributed video streaming platform designed for scalability, high throughput, reliability and independent service deployment.

This monorepo groups services into pillars based on business domains and shared technical capabilities.

## Architecture

Streamix follows a distributed, domain-oriented microservices architecture guided by the following principles:

- Independent service deployment and data ownership.
- Synchronous communication through REST and gRPC.
- Asynchronous communication through Kafka and RabbitMQ.
- Centralized API routing and dynamic service discovery.
- Horizontal scalability, fault isolation, and resilience.
- Containerized and serverless deployment models based on workload characteristics.

## Technology stack

| Category | Technologies |
| --- | --- |
| Language | Java 21 |
| Frameworks | Spring Boot, Spring Cloud |
| Client-facing APIs | REST |
| Inter-service communication | gRPC |
| Asynchronous messaging | Apache Kafka, RabbitMQ |
| Build automation | Gradle |
| Testing | JUnit, Mockito, Testcontainers |
| Code quality | Spotless, JaCoCo, Codecov |
| CI/CD | GitHub Actions |
| Containerization | Docker |

## Repository structure

| Directory | Purpose |
| --- | --- |
| [platform/](platform/) | Independently deployable services providing shared technical capabilities. |
| [services/](services/) | Independently deployable services providing domain-specific business capabilities. |
| [libraries/](libraries/README.md) | Shared libraries and communication contracts. |
| [gradle/](gradle/) | Gradle wrapper, formatting and coverage configuration. |
| [local/](local/) | Local development infrastructure and supporting configuration. |
| `iac/` | Reserved for infrastructure as code. |
| [docs/](docs/) | Architecture documentation, design decisions and service flows. |

## Service catalog

Streamix services are organized into pillars that represent shared technical capabilities or distinct business domains. Each pillar defines a distinct area of responsibility within the platform.

### Platform services

| Pillar | Service | Responsibility |
| --- | --- | --- |
| Core | [Discovery](platform/core/discovery/) | Dynamic service registration and discovery. |
| Core | [Gateway](platform/core/gateway/) | API routing, request authentication and access control. |

### Business services

| Pillar | Service | Responsibility |
| --- | --- | --- |
| Accounts | [Profile](services/accounts/profile/) | User profiles, avatars and personalization preferences. |
| Accounts | [Session](services/accounts/session/) | User sessions, token lifecycle and device management. |
| Accounts | [User](services/accounts/user/) | User accounts, authentication and credential management. |
| Comms | [Email](services/comms/email/) | Email delivery, message templates and email preferences. |

## License

The Streamix platform is proprietary. All rights reserved. See the [LICENSE](LICENSE) file for details.

## Contact

For questions about Streamix, please [contact the project owner](https://www.mariuszilinskas.com/contact).

---

###### © 2024–present Marius Zilinskas. All rights reserved.
