# CI/CD

Streamix uses GitHub Actions to automate code validation, builds, testing, coverage reporting and shared library publishing.

## Continuous integration

| Workflow | Purpose |
| --- | --- |
| Conventional Commits | Validates pull request titles. |
| Spotless | Verifies source code formatting. |
| Build | Builds and tests affected Gradle projects. |

The [Build workflow](../../.github/workflows/build.yml) runs on pushes and pull requests targeting `main` and supports manual dispatch.

Build selection is based on changed paths. Application changes trigger affected builds, while shared library changes trigger the library build and all application builds. Manual dispatch runs all builds.

## Code coverage

The [Codecov workflow](../../.github/workflows/codecov.yml) is manually triggered on `main`. It collects JaCoCo reports from shared libraries and applications and uploads combined coverage to Codecov.

## Container packaging

Each application has a Dockerfile for packaging its executable Spring Boot JAR into a container image.

Use the repository root as the Docker build context to make application source code and shared libraries available during image creation.

Refer to individual service READMEs for build instructions, such as the [Discovery Docker build instructions](../../platform/core/discovery/README.md#build-a-docker-image).
