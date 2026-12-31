# Streamix Video Streaming Platform

[![Build](https://img.shields.io/github/actions/workflow/status/mzilin/streamix-platform/build.yml?branch=main&event=push&label=Build&logo=github&logoColor=white&style=flat)](https://github.com/mzilin/streamix-platform/actions/workflows/build.yml)
[![Coverage](https://img.shields.io/codecov/c/github/mzilin/streamix-platform/main?label=Coverage&logo=codecov&logoColor=white&style=flat)](https://codecov.io/gh/mzilin/streamix-platform)
<picture><img alt="Status" src="https://img.shields.io/badge/Status-In_Progress-F5C910?style=flat"></picture>

Streamix is a cloud-native, distributed video streaming platform designed for scalability, high throughput, reliability and independent service deployment.

This monorepo groups services into pillars based on business domains and shared technical capabilities.

## High-level architecture

Spring Cloud Gateway routes client API requests to backend services and validates access tokens on protected routes. Eureka serves as the service registry and supports dynamic service discovery and load balancing.

Services own their data and communicate synchronously over REST and gRPC or asynchronously through Kafka and RabbitMQ. Streamix uses containers and serverless functions based on workload requirements.

The diagram shows how frontend clients interact with the platform's core infrastructure and service clusters.

<p align="center">
  <img src="docs/diagrams/high-level-architecture.png" alt="Streamix high-level architecture" style="max-width: 800px; width: 100%; height: auto;"/>
</p>

## Technology stack

<table>
  <thead>
    <tr>
      <th scope="col" width="250px" align="left">Category</th>
      <th scope="col" width="250px" align="left">Technologies</th>
    </tr>
  </thead>
  <tbody valign="top">
    <tr>
      <td>Language</td>
      <td>Java 21</td>
    </tr>
    <tr>
      <td>Frameworks</td>
      <td>Spring Boot, Spring Cloud</td>
    </tr>
    <tr>
      <td>Client-facing APIs</td>
      <td>REST</td>
    </tr>
    <tr>
      <td>Inter-service communication</td>
      <td>gRPC</td>
    </tr>
    <tr>
      <td>Asynchronous messaging</td>
      <td>Apache Kafka, RabbitMQ</td>
    </tr>
    <tr>
      <td>Build automation</td>
      <td>Gradle</td>
    </tr>
    <tr>
      <td>Testing</td>
      <td>JUnit, Mockito, Testcontainers</td>
    </tr>
    <tr>
      <td>Coverage</td>
      <td>JaCoCo, Codecov</td>
    </tr>
    <tr>
      <td>CI/CD</td>
      <td>GitHub Actions</td>
    </tr>
    <tr>
      <td>Containerization</td>
      <td>Docker</td>
    </tr>
  </tbody>
</table>

## Repository structure

<table>
  <thead>
    <tr>
      <th scope="col" width="120px" align="left">Directory</th>
      <th scope="col" width="720px" align="left">Purpose</th>
    </tr>
  </thead>
  <tbody valign="top">
    <tr>
      <td><a href="platform/">platform/</a></td>
      <td>Independently deployable applications providing shared technical capabilities.</td>
    </tr>
    <tr>
      <td><a href="services/">services/</a></td>
      <td>Independently deployable applications implementing domain-specific business capabilities.</td>
    </tr>
    <tr>
      <td><a href="libraries/">libraries/</a></td>
      <td>Shared libraries and inter-service communication contracts.</td>
    </tr>
    <tr>
      <td><a href="gradle/">gradle/</a></td>
      <td>Shared Gradle configuration, formatting and coverage rules.</td>
    </tr>
    <tr>
      <td><a href="local/">local/</a></td>
      <td>Local development infrastructure and supporting configuration.</td>
    </tr>
    <tr>
      <td><code>iac/</code></td>
      <td>Reserved for infrastructure as code.</td>
    </tr>
    <tr>
      <td><a href="docs/">docs/</a></td>
      <td>Architecture documentation, engineering standards and development guides.</td>
    </tr>
  </tbody>
</table>

## Service catalog

Streamix groups services into pillars by shared technical capability or business domain. Each pillar defines a distinct area of responsibility within the platform.

### Platform services

<table>
  <thead>
    <tr>
      <th scope="col" width="120px" align="left">Pillar</th>
      <th scope="col" width="120px" align="left">Service</th>
      <th scope="col" width="600px" align="left">Responsibility</th>
    </tr>
  </thead>
  <tbody valign="top">
    <tr>
      <td>Core</td>
      <td align="left"><a href="platform/core/discovery/">Discovery</a></td>
      <td>Maintains a registry of running service instances for routing and load balancing.</td>
    </tr>
    <tr>
      <td>Core</td>
      <td align="left"><a href="platform/core/gateway/">Gateway</a></td>
      <td>Routes client API requests and validates access tokens on protected routes.</td>
    </tr>
  </tbody>
</table>

### Business services

<table>
  <thead>
    <tr>
      <th scope="col" width="120px" align="left">Pillar</th>
      <th scope="col" width="120px" align="left">Service</th>
      <th scope="col" width="600px" align="left">Responsibility</th>
    </tr>
  </thead>
  <tbody valign="top">
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/profile/">Profile</a></td>
      <td>Manages user profiles, avatar selection and profile preferences.</td>
    </tr>
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/session/">Session</a></td>
      <td>Issues access and refresh tokens, rotates refresh tokens and revokes sessions on sign-out.</td>
    </tr>
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/user/">User</a></td>
      <td>Manages account registration, email verification, sign-in, passwords and account lifecycle.</td>
    </tr>
    <tr>
      <td>Comms</td>
      <td align="left"><a href="services/comms/email/">Email</a></td>
      <td>Sends transactional emails and manages email templates and preferences.</td>
    </tr>
  </tbody>
</table>

## Documentation

- [Architecture](docs/architecture.md) covers the platform architecture and service boundaries.
- [Coding standards](docs/coding-standards.md) describe the engineering and development conventions used across Streamix.
- [Library integration](docs/libraries.md) covers shared libraries and service communication contracts.
- [Local development](docs/guides/local-development.md) covers setting up the environment, running services and running tests locally.
- [CI/CD](docs/guides/ci-cd.md) covers automated builds, tests and coverage checks.

## License

The Streamix platform is proprietary. All rights reserved. See the [LICENSE](LICENSE) file for details.

## Contact

For questions about Streamix, please [contact the project owner](https://www.mariuszilinskas.com/contact).

---

###### © 2024–present Marius Zilinskas. All rights reserved.
