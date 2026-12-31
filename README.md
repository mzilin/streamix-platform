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

<table>
  <thead>
    <tr>
      <th scope="col" width="280px" align="left">Category</th>
      <th scope="col" width="280px" align="left">Technologies</th>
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
      <th scope="col" width="680px" align="left">Purpose</th>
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
      <th scope="col" width="120px" align="center">Service</th>
      <th scope="col" width="560px" align="left">Responsibility</th>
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
      <th scope="col" width="120px" align="center">Service</th>
      <th scope="col" width="560px" align="left">Responsibility</th>
    </tr>
  </thead>
  <tbody valign="top">
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/profile/">Profile</a></td>
      <td>Manages user profiles, avatar selection and user profile preferences.</td>
    </tr>
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/session/">Session</a></td>
      <td>Issues access and refresh tokens, rotates refresh tokens and revokes sessions on signout.</td>
    </tr>
    <tr>
      <td>Accounts</td>
      <td align="left"><a href="services/accounts/user/">User</a></td>
      <td>Manages account registration, email verification, signin, passwords and account lifecycle.</td>
    </tr>
    <tr>
      <td>Comms</td>
      <td align="left"><a href="services/comms/email/">Email</a></td>
      <td>Sends transactional emails and manages templates and email preferences.</td>
    </tr>
  </tbody>
</table>

## Documentation

- [Architecture](docs/architecture.md): Understand the platform architecture and service boundaries.
- [Coding standards](docs/coding-standards.md): Follow the engineering and development conventions used across Streamix.
- [Library integration](docs/libraries.md): Integrate shared libraries and understand service communication contracts.
- [Local development](docs/guides/local-development.md): Set up the environment, run services and execute tests locally.
- [CI/CD](docs/guides/ci-cd.md): Understand automated builds, testing and coverage checks.

## License

The Streamix platform is proprietary. All rights reserved. See the [LICENSE](LICENSE) file for details.

## Contact

For questions about Streamix, please [contact the project owner](https://www.mariuszilinskas.com/contact).

---

###### © 2024–present Marius Zilinskas. All rights reserved.
