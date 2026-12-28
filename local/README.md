# Local Infrastructure

See the [local development guide](../docs/guides/local-development.md) for setup, networking, and optional stacks.

## Folder structure

```text
local/
├── kafka/                            # Topic and schema initialization
├── monitoring/                       # Observability configuration
├── rabbitmq/                         # Broker definitions
├── docker-compose.elasticsearch.yml  # Elasticsearch infrastructure
├── docker-compose.services.yml       # Additional application services
└── docker-compose.yml                # Core platform infrastructure
```

## Core Docker Compose commands

Run from the repository root.

### Stop containers

```bash
docker compose -f local/docker-compose.yml down --remove-orphans
```

### Start containers

```bash
docker compose -f local/docker-compose.yml up -d
```

```bash
docker compose -f local/docker-compose.yml -f local/docker-compose.services.yml up -d
```
