# Streamix Shared Libraries

## Table of Contents

* [Introduction](#introduction)
* [Packages](#packages)
  * [streamix-contracts-grpc](#streamix-contracts-grpc)
  * [streamix-contracts-kafka](#streamix-contracts-kafka)
  * [streamix-contracts-rabbitmq](#streamix-contracts-rabbitmq)
  * [streamix-cryptography](#streamix-cryptography)
  * [streamix-data-masking](#streamix-data-masking)
  * [streamix-service-catalog](#streamix-service-catalog)
  * [streamix-grpc-commons](#streamix-grpc-commons)
  * [streamix-messaging-core](#streamix-messaging-core)
  * [streamix-messaging-kafka](#streamix-messaging-kafka)
  * [streamix-messaging-rabbitmq](#streamix-messaging-rabbitmq)
  * [streamix-observability](#streamix-observability)
  * [streamix-security](#streamix-security)
  * [streamix-web-commons](#streamix-web-commons)
* [Testing](#testing)

## Introduction

The `libraries/` directory is a Gradle multi-project build for shared Streamix code and contracts. Each consuming application's Gradle settings include `libraries/` as a composite build, so Gradle resolves the modules from the same checkout. Run the Gradle commands below from the `streamix-platform` repository root.

## Packages

### streamix-contracts-grpc

Shared library that generates gRPC service stubs and message types from the Streamix Protobuf contracts. Services use the generated types on both sides of each RPC.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-grpc:1.0.1'
```

No auto-configuration. The library exposes generated Java classes only; channel and stub wiring is the service's responsibility.

#### Services

| Service               | RPC Methods                                                     | Server                    | Allowed callers                                   |
|-----------------------|-----------------------------------------------------------------|---------------------------|---------------------------------------------------|
| `UserService`         | `GetAuthDetailsByEmail`, `GetAuthDetailsByUserId`, `GetUser`    | `streamix-accounts-user`  | `streamix-auth-identity`, `streamix-auth-session` |
| `RegistrationService` | `RegisterUser`                                                  | `streamix-accounts-user`  | `streamix-auth-identity`                          |
| `PasswordService`     | `VerifyPassword`                                                | `streamix-auth-identity`  | `streamix-accounts-user`                          |
| `TokenService`        | `IssueTokens`                                                   | `streamix-auth-session`   | `streamix-auth-identity`                          |

Shared enum types (`UserRole`, `UserAuthority`, `UserStatus`) are defined in `com.mariuszilinskas.streamix.contracts.grpc.user` and imported by any service-level message that references them.

#### Usage

Use the generated builder API to construct requests and parse responses:

```java

IssueTokensRequest request = IssueTokensRequest.newBuilder()
        .setUserId(userId.toString())
        .addRoles(UserRole.USER_ROLE_USER)
        .addAuthorities(UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS)
        .setStatus(UserStatus.USER_STATUS_ACTIVE)
        .build();
```

---

### streamix-contracts-kafka

Shared library that generates Java event classes from the Streamix Avro schemas. Services use the generated types to produce and consume Kafka events.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-kafka:1.0.1'
```

No auto-configuration. The library exposes generated Java classes only; wiring is the service's responsibility.

#### Events

| Class                   | Published by            | Fields                                                                                     |
|-------------------------|-------------------------|--------------------------------------------------------------------------------------------|
| `UserRegistered`        | `streamix-accounts-user` | `eventId`, `eventVersion`, `occurredAt`, `userId`, `email`, `firstName`, `lastName`, `country` |
| `UserEmailVerified`      | `streamix-auth-identity` | `eventId`, `eventVersion`, `occurredAt`, `userId`, `email`                                    |
| `UserDeletionRequested` | `streamix-auth-identity` | `eventId`, `eventVersion`, `occurredAt`, `userId`                                             |
| `UserDeleted`           | Pending implementation in `streamix-accounts-user` | `eventId`, `eventVersion`, `occurredAt`, `userId`                 |

All events share the same envelope fields (`eventId` UUID, `eventVersion` string, `occurredAt` timestamp-millis) and are defined as Avro schemas (`.avsc`) under `src/main/avro/`. Java classes are generated at build time by the [Avro Gradle plugin](https://github.com/davidmc24/gradle-avro-plugin).

#### Usage

Use the generated classes directly when building or consuming Kafka messages. The generated API uses `UUID` for IDs and `Instant` for timestamps. Account encrypts the email and names before storing the `UserRegistered` event in its outbox.

```java

UserRegistered event = UserRegistered.newBuilder()
        .setEventId(UUID.randomUUID())
        .setEventVersion("1.0")
        .setOccurredAt(clock.instant())
        .setUserId(userId)
        .setEmail(encryptedEmail)
        .setFirstName(encryptedFirstName)
        .setLastName(encryptedLastName)
        .setCountry(country)
        .build();
```

---

### streamix-contracts-rabbitmq

Shared library that defines typed Java records for Streamix RabbitMQ email requests. Producers and consumers use the same record types.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-rabbitmq:1.0.1'
```

No auto-configuration. The library exposes Java records only; exchange, queue, and binding configuration is the service's responsibility.

#### Messages

| Class                        | Published by              | Fields                                                              |
|------------------------------|---------------------------|---------------------------------------------------------------------|
| `WelcomeEmailRequested`      | `streamix-auth-identity`  | `userId`, `firstName`, `email`                                      |
| `VerificationEmailRequested` | `streamix-auth-identity`  | `userId`, `firstName`, `email`, `verificationToken`                 |
| `PasswordResetEmailRequested`| `streamix-auth-identity`  | `userId`, `firstName`, `email`, `resetToken`                        |

All messages are plain Java records serialized via Jackson JSON. No schema definition files — the record structure is the contract.

#### Usage

Construct the record and pass it to your outbox service or to a `RabbitTemplate` configured with a JSON message converter.

```java

VerificationEmailRequested message = new VerificationEmailRequested(
        user.getId(),
        user.getFirstName(),
        user.getEmail(),
        verificationToken);
```

The outbox publishes JSON without type headers. Multi-handler listeners need a converter that can resolve the record type. If you use type headers, allowlist supported types.

---

### streamix-cryptography

Shared library that provides field-level encryption for sensitive data and deterministic HMAC-SHA-256 hashing for lookups.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-cryptography:1.0.1'
```

Spring Boot selects a `FieldEncryptionService` implementation using `streamix.cryptography.provider`.

#### What activates automatically

| `streamix.cryptography.provider` | Implementation registered                            |
|-------------------------|---------------------------------------------------------------|
| `local`                 | `LocalKeyFieldEncryptionServiceImpl` — AES/GCM with a local Base64-encoded key |
| `kms`                   | `KmsFieldEncryptionServiceImpl` — delegates encrypt/decrypt to AWS KMS          |

Set `streamix.cryptography.hmac-key` to register `DeterministicHashService` independently of the encryption provider.

#### Configuration

**Local provider** (`application.yml`):
```yaml
streamix:
  cryptography:
    provider: local
    encryption-key: ${FIELD_ENCRYPTION_KEY}
```

**KMS provider** (`application.yml`):
```yaml
streamix:
  cryptography:
    provider: kms
    kms-key-id: ${KMS_KEY_ID}
    aws-region: ${AWS_REGION}
```

For deterministic lookups, set `streamix.cryptography.hmac-key` to a Base64-encoded key, for example `${HMAC_KEY}`, and inject `DeterministicHashService`.

#### Usage

Inject `FieldEncryptionService` and call `encrypt` / `decrypt`:

```java
@Service
public class UserService {

    private final FieldEncryptionService encryption;

    public UserService(FieldEncryptionService encryption) {
        this.encryption = encryption;
    }

    public void saveUser(User user) {
        user.setEmail(encryption.encrypt(user.getEmail()));
        userRepository.save(user);
    }

    public String getEmail(User user) {
        return encryption.decrypt(user.getEmail());
    }
}
```

#### Overriding a bean

Register your own `FieldEncryptionService`, `DeterministicHashService`, or `KmsClient` bean to replace the corresponding default.

---

### streamix-data-masking

Shared library that provides PII-safe masking for use in logs and audit trails. Exposes a single `MaskingService` bean with well-defined masking strategies, and a `Loggable` interface that lets DTOs define their own safe log representation.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-data-masking:1.0.1'
```

No `@EnableXxx` annotation is required. `MaskingService` is registered automatically on startup.

#### Masking strategies

| Strategy  | Rule                                                        | Example                                     |
|-----------|-------------------------------------------------------------|---------------------------------------------|
| `FULL`    | Replace every character with `*`                            | `hello` → `*****`                           |
| `PARTIAL` | Keep the first and last characters for inputs of three or more characters. Mask the last character for two and the only character for one. | `hello` → `h***o`, `he` → `h*`, `h` → `*` |
| `EMAIL`   | Keep the first character of each dot-delimited segment on either side of `@`. Fully mask single-character segments. Use `PARTIAL` for inputs without `@`. | `lmarie.ali@gmail.com` → `l*****.a**@g****.c**` |

#### Usage

Inject `MaskingService` and call the appropriate method directly:

```java
logger.info("Registering user: {}", maskingService.maskEmail(email));
logger.info("Card: {}", maskingService.maskPartial(cardNumber));
```

Or implement `Loggable` on a DTO to encapsulate the masking logic:

```java
public record CreateUserRequest(String email, String phone) implements Loggable {

    @Override
    public Object getLoggable() {
        return new Log(Masking.maskEmail(email), Masking.maskPartial(phone));
    }

    private record Log(String email, String phone) {}
}

// in a service:
logger.info("Received: {}", request.getLoggable());
```

#### Overriding a bean

The default `MaskingServiceImpl` bean is guarded with `@ConditionalOnMissingBean`. Register your own `MaskingService` bean to replace it.

---

### streamix-service-catalog

The catalog is a Java library with no runtime dependencies. `StreamixService` provides the discovery ID and `StreamixCluster` for each service. `StreamixService.fromId("accounts-user")` performs an exact lookup. Use the declared ID for discovery. Enum names identify route targets in gateway configuration.

HTTP and gRPC clients look up outbound keys by service ID. Catalog membership never creates a route or grants permission. Add new IDs to the catalog in the same change as any consumers that reference them.

### streamix-grpc-commons

Use `streamix-grpc-commons` with the Spring Boot gRPC starters for the transports the application needs. The module exposes `streamix-service-catalog` and uses the shared security and observability libraries. Generated stubs belong to `streamix-contracts-grpc`.

#### Configuration

Identity accepts credentials from Gateway and Account. It calls Account and Session. Each entry may use a separate secret or reuse an existing one.

```yaml
spring:
  application:
    name: auth-identity
streamix:
  security:
    inbound-keys:
      core-gateway: ${GATEWAY_IDENTITY_API_KEY}
      accounts-user: ${USER_IDENTITY_API_KEY}
    outbound-keys:
      accounts-user: ${IDENTITY_USER_API_KEY}
      auth-session: ${IDENTITY_SESSION_API_KEY}
```

Declare the service's own policy and stub beans in its configuration.

```java

@Bean
GrpcAccessPolicy grpcAccessPolicy() {
    return GrpcAccessPolicy.builder()
            .allow(PasswordServiceGrpc.getVerifyPasswordMethod(), StreamixService.ACCOUNTS_USER)
            .build();
}

@Bean
UserServiceGrpc.UserServiceBlockingStub userServiceStub(StreamixGrpcChannelFactory channels) {
    return UserServiceGrpc.newBlockingStub(channels.get(StreamixService.ACCOUNTS_USER));
}
```

Use plain `@GrpcService`. The global interceptor validates the caller's inbound key and checks the claimed caller against the method allowlist before populating logging context. Unlisted methods are denied. Any catalog entry, including the gateway, can be explicitly allowed. The default server configuration requires a policy bean and at least one configured inbound key at startup. An allowlisted caller with a missing inbound key entry is rejected when it calls.

The factory derives `discovery:///accounts-user` from `StreamixService.ACCOUNTS_USER` and reuses one Spring-managed channel per destination. No client YAML is required. The client attaches correlation metadata, the local ID and destination key, and a fresh deadline on each call. `streamix.grpc.deadline-ms` defaults to 5000. An explicit call deadline takes precedence.

Explicit `Channel` beans can coexist with the shared channel factory. Provide a `StreamixGrpcChannelFactory` bean to replace the default. An existing `GrpcApiKeyServerInterceptor` leaves server interceptor wiring with the application. Remove that wiring and per-service observability annotations together when adopting `GrpcAccessPolicy`.

#### Discovery resolver

With a Spring Cloud `DiscoveryClient` bean, the provider registers for the lifetime of the application context. The shared factory initialises the provider before creating channels. DNS remains the default for unqualified addresses. Configure `spring.grpc.client.channel.<id>` only for overrides. TLS and other channel settings can omit `target` to keep catalog discovery. An explicit `static://host:port` target requires the `dev`, `local`, `ci` or `test` profile. Explicit targets and their outbound keys are validated at startup. Implicit targets are checked when the channel is first requested.

Advertise the gRPC server port in Eureka.

```yaml
eureka:
  instance:
    metadata-map:
      "[gRPC_port]": ${spring.grpc.server.port}
```

Instances without a valid gRPC port are skipped. If none qualify, calls fail with `UNAVAILABLE`. Static addresses and plaintext are for local development only.

---

### streamix-messaging-core

Transport-agnostic foundation for the **Transactional Outbox Pattern**. Provides the shared event model, repository contract, relay engine, retry policy, and metrics. Services do not depend on this module directly — they depend on one or both of the transport modules below, which expose all core types transitively.

#### What activates automatically

| Classpath contains                     | What gets registered              |
|----------------------------------------|-----------------------------------|
| Always (auto-configuration is present) | `OutboxRetryPolicy`, `Clock`      |
| `micrometer-core` + `MeterRegistry` bean | `OutboxMetrics`                 |

> `OutboxRelayTemplate` is **not** auto-registered. Each service must instantiate and schedule it manually.

#### Setup

#### Database migration

Before defining your event entity, create the `outbox_events` table. Copy this Flyway migration file into your service:

```sql
-- File: src/main/resources/db/migration/V<n>__create_outbox_tables_and_indexes.sql

SET search_path TO <your_service_schema>;  -- replace with your service schema

CREATE TABLE outbox_events (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(150) NOT NULL,
    destination     VARCHAR(20)  NOT NULL,
    topic           VARCHAR(255),
    routing_key     VARCHAR(255),
    exchange_name   VARCHAR(255),
    payload_bytes   BYTEA,
    payload_json    JSONB,
    schema_id       INTEGER,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,
    attempts        INTEGER      NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    failed_at       TIMESTAMPTZ,
    last_error      TEXT,
    claimed_by      VARCHAR(255),
    claimed_at      TIMESTAMPTZ,
    claim_token     UUID,

    CONSTRAINT pk_outbox_events PRIMARY KEY (id),
    CONSTRAINT ck_outbox_events_destination CHECK (destination IN ('KAFKA', 'RABBITMQ')),
    CONSTRAINT ck_outbox_events_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_outbox_events_publication_state CHECK (published_at IS NULL OR failed_at IS NULL)
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events (next_attempt_at, created_at)
    WHERE published_at IS NULL AND failed_at IS NULL;

CREATE INDEX idx_outbox_events_aggregate_id ON outbox_events (aggregate_id);

CREATE INDEX idx_outbox_events_claimed_at ON outbox_events (claimed_at) WHERE claimed_at IS NOT NULL;
```

> Replace `<your_service_schema>` with your service's PostgreSQL schema name. The version number (`V<n>`) is chosen by the service. Additional columns or indexes can be added in a later migration without modifying this baseline.

**1. Define your event entity** by extending `AbstractOutboxEvent`:

```java
@Entity
@Table(name = "outbox_events", schema = "my_service")
public class OutboxEvent extends AbstractOutboxEvent {

    protected OutboxEvent() {}

    public OutboxEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        super(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
    }

    public OutboxEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payloadJson,
            Instant createdAt
    ) {
        super(aggregateId, eventType, exchangeName, routingKey, payloadJson, createdAt);
    }
}
```

**2. Define your repository** by extending `OutboxEventRepositoryBase`:

```java
@Repository
public interface OutboxEventRepository extends OutboxEventRepositoryBase<OutboxEvent> {
}
```

**3. Wire the relay** in a `@Configuration` class:

```java
@Configuration
@RequiredArgsConstructor
public class OutboxRelayConfig {

    private final OutboxEventRepository repository;
    private final List<OutboxPublisher> publishers;
    private final OutboxRelayProperties properties;
    private final OutboxRetryPolicy retryPolicy;
    private final TransactionTemplate transactionTemplate;
    private final ObjectProvider<OutboxMetrics> metricsProvider;

    @Bean
    public OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate() {
        return new OutboxRelayTemplate<>(
                repository,
                publishers,
                properties,
                retryPolicy,
                transactionTemplate,
                metricsProvider.getIfAvailable());
    }
}
```

**4. Schedule the relay** in a separate `@Component`. Enable scheduling with `@EnableScheduling` on the application or a configuration class.

```java
@Component
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate;

    @Scheduled(fixedDelayString = "${streamix.outbox.relay.fixed-delay-ms}")
    public void relay() {
        outboxRelayTemplate.relay();
    }
}
```

#### Relay configuration

```yaml
streamix:
  outbox:
    relay:
      fixed-delay-ms: 5000   # service-configured delay between scheduled runs
      batch-size: 50          # events per relay() run (default: 50)
      max-attempts: 10        # retries before FAILED (default: 10)
      base-backoff-ms: 5000   # initial retry delay in ms (default: 5000)
      max-backoff-ms: 160000  # maximum retry delay in ms (default: 160000)
      lease-duration-ms: 30000
```

#### Delivery guarantee

Events are published with **at-least-once** delivery — consumers must be idempotent. Retries use exponential backoff with ±25% jitter. An event is marked `FAILED` after exhausting `max-attempts`.

#### Metrics (when Micrometer is present)

| Metric                    | Tags          |
|---------------------------|---------------|
| `outbox.events.published` | `destination` |
| `outbox.events.failed`    | `destination` |
| `outbox.events.retried`   | `destination` |
| `outbox.relay.duration`   | —             |

---

### streamix-messaging-kafka

Kafka-specific implementation of the outbox pattern. Depends on `streamix-messaging-core` and exposes all core types transitively.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-kafka:1.0.1'
```

No `@EnableXxx` annotation is required. Beans are registered automatically based on what is on the classpath.

#### What activates automatically

| Classpath contains                            | What gets registered    |
|-----------------------------------------------|-------------------------|
| `spring-kafka` + `KafkaProperties` bean       | `outboxKafkaTemplate`   |
| `spring-kafka` + `outboxKafkaTemplate` bean   | `KafkaOutboxPublisher`  |
| Spring Boot Kafka listener support + `streamix.messaging.kafka.listener.enabled=true` + a bean named `kafkaTemplate` | `dltKafkaTemplate` and the DLT error handler |
| Same listener support and flag + `DefaultErrorHandler` and `ConsumerFactory` beans | Kafka listener container factory when the service has no existing factory |

#### Setup

**Define your outbox service** by extending `KafkaOutboxService`.

```java
@Service
public class MyOutboxService extends KafkaOutboxService<OutboxEvent> {

    public MyOutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            KafkaAvroSerializer kafkaAvroSerializer,
            Clock clock
    ) {
        super(repository, objectMapper, kafkaAvroSerializer, clock);
    }

    @Override
    protected OutboxEvent createKafkaEvent(
            UUID aggregateId,
            String eventType,
            String topic,
            byte[] payloadBytes,
            JsonNode payloadJson,
            Integer schemaId,
            Instant createdAt
    ) {
        return new OutboxEvent(
                aggregateId,
                eventType,
                topic,
                payloadBytes,
                payloadJson,
                schemaId,
                createdAt);
    }
}
```

**Save events** from within a `@Transactional` method:

```java
myOutboxService.save(aggregateId, "UserRegistered", "streamix.user.registered", kafkaPayload);
```

> `KafkaOutboxService` uses `Propagation.MANDATORY` — it will throw if called outside an active transaction.

#### Configuration

```yaml
streamix:
  outbox:
    relay:
      kafka:
        publish-timeout-ms: 10000
  messaging:
    kafka:
      listener:
        enabled: true
```

#### Overriding a bean

`outboxKafkaTemplate` and `KafkaOutboxPublisher` are guarded with `@ConditionalOnMissingBean`. Register your own bean of the same name or type to replace the default.

---

### streamix-messaging-rabbitmq

RabbitMQ-specific implementation of the outbox pattern. Depends on `streamix-messaging-core` and exposes all core types transitively.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-rabbitmq:1.0.1'
```

No `@EnableXxx` annotation is required. Beans are registered automatically based on what is on the classpath.

#### What activates automatically

| Classpath contains                                   | What gets registered          |
|------------------------------------------------------|-------------------------------|
| `spring-rabbit` + `ConnectionFactory` bean           | `outboxRabbitTemplate`        |
| `spring-rabbit` + `outboxRabbitTemplate` bean        | `RabbitMqOutboxPublisher`     |
| `spring-rabbit` + `streamix.messaging.rabbitmq.listener.enabled=true` | `JacksonJsonMessageConverter` |

#### Setup

**Define your outbox service** by extending `RabbitMqOutboxService`:

```java
@Service
public class MyOutboxService extends RabbitMqOutboxService<OutboxEvent> {

    public MyOutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        super(repository, objectMapper, clock);
    }

    @Override
    protected OutboxEvent createRabbitMqEvent(
            UUID aggregateId,
            String eventType,
            String exchangeName,
            String routingKey,
            JsonNode payload,
            Instant createdAt
    ) {
        return new OutboxEvent(
                aggregateId,
                eventType,
                exchangeName,
                routingKey,
                payload,
                createdAt);
    }
}
```

**Save events** from within a `@Transactional` method:

```java
myOutboxService.save(
        aggregateId,
        "WelcomeEmailRequest",
        "my.exchange",
        "my.routing.key",
        rabbitPayload);
```

> `RabbitMqOutboxService` uses `Propagation.MANDATORY` — it will throw if called outside an active transaction.

#### Configuration

Enable publisher confirms in `application.yml`:

```yaml
spring:
  rabbitmq:
    publisher-confirm-type: correlated
    publisher-returns: true

streamix:
  outbox:
    relay:
      rabbitmq:
        confirm-timeout-ms: 5000
  messaging:
    rabbitmq:
      listener:
        enabled: true
```

#### Overriding a bean

`outboxRabbitTemplate` and `RabbitMqOutboxPublisher` are guarded with `@ConditionalOnMissingBean`. Register your own bean of the same name or type to replace the default.

---

#### Using both Kafka and RabbitMQ

Add both transport artifacts and define two separate outbox services. Inject them independently — both participate in the same caller-managed database transaction.

```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-kafka:1.0.1'
implementation 'com.mariuszilinskas.streamix:streamix-messaging-rabbitmq:1.0.1'
```

```java
@Service
@RequiredArgsConstructor
public class MyBusinessService {

    private final MyKafkaOutboxService kafkaOutboxService;
    private final MyRabbitMqOutboxService rabbitMqOutboxService;

    @Transactional
    public void processOrder(Order order) {
        orderRepository.save(order);
        kafkaOutboxService.save(order.getId(), "OrderPlaced", "orders.topic", kafkaPayload);
        rabbitMqOutboxService.save(
                order.getId(),
                "OrderPlaced",
                "orders.exchange",
                "order.placed",
                rabbitPayload);
    }
}
```

---

### streamix-observability

Shared library that propagates `correlation_id` and `user_id` through MDC (Mapped Diagnostic Context) across all transport layers — HTTP, gRPC, RabbitMQ, Kafka, and async threads.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-observability:1.0.1'
```

#### What activates automatically

| Condition | What gets registered |
| --- | --- |
| Servlet web application with `jakarta.servlet-api` | `LoggingFilter` for inbound servlet requests |
| `grpc-api` | `GrpcServerInterceptor` and `GrpcClientInterceptor` beans, wired by the default `streamix-grpc-commons` configuration |
| `spring-rabbit` | `RabbitMqConsumerInterceptor` and `RabbitMqProducerPostProcessor` beans. The producer post-processor is attached when a `RabbitTemplate` bean is available. |
| `spring-kafka` | `KafkaConsumerInterceptor` bean. The producer interceptor is registered when a `DefaultKafkaProducerFactory` bean is available. |
| Spring `TaskDecorator` on the classpath | `MdcTaskDecorator` bean for executors that use it |

The shared Kafka listener factory attaches the consumer interceptor when available. With a custom Kafka factory, register it as a record interceptor. Attach the RabbitMQ consumer interceptor to the listener container's advice chain.

#### MDC keys set per request

| Key              | Source                                     |
|------------------|--------------------------------------------|
| `correlation_id` | `X-Correlation-Id` header / generated UUID |
| `user_id`        | `X-User-Id` header                         |
| `service`        | `spring.application.name`                  |
| `environment`    | `spring.profiles.active`                   |

Set `spring.application.name` to the service's catalog ID and activate the appropriate Spring profile.

#### Overriding a bean

Provide a bean of the same type to replace a default filter, interceptor, post-processor, or task decorator. Supplying a custom `LoggingFilter` also disables the library's filter registration and its configured order.

---

### streamix-security

Shared library that enforces API key authentication for inbound requests and provides a service for attaching API keys to outbound requests across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-security:1.0.1'
```

`StreamixApiKeyAutoConfiguration` resolves `spring.application.name` against the catalog. Configure `inbound-keys` by caller ID and `outbound-keys` by destination ID. Use exact catalog IDs. The sender's entry for the destination must match the receiver's entry for the sender. Outbound-only applications such as the gateway can omit inbound keys.

```yaml
spring:
  application:
    name: accounts-profile
streamix:
  security:
    inbound-keys:
      core-gateway: ${GATEWAY_PROFILE_API_KEY}
```

The gateway, direct HTTP clients and gRPC clients all use `OutboundApiKeyService`. For example, an HTTP client calling Account can use the following request customiser.

```java
.headers(headers -> keys.apply(StreamixService.ACCOUNTS_USER, headers))
```

`apply` replaces both `X-Service-Name` and `X-API-Key`. `getApiKey(target)` uses the same destination lookup for gRPC. Both methods also accept an exact catalog ID. No fallback is made to another key.

Servlet applications receive `HttpApiKeyFilter`, `RoleAuthenticationFilter` and a stateless `SecurityFilterChain`. Reactive applications keep their own web security. The servlet filter returns HTTP 401 for missing, duplicate or incorrect credentials and for callers without an inbound entry. gRPC also requires method permission.

Receivers compare keys in constant time. Callers sharing a secret can claim each other's IDs wherever that secret is accepted. Rotate with all holders. Never log keys or put them in discovery metadata.

---

### streamix-web-commons

Shared library that provides standardised HTTP error response DTOs, validation message constants, and utilities for consistent error handling across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-web-commons:1.0.1'
```

#### What it provides

| Class / Constant       | Purpose                                                                          |
|------------------------|----------------------------------------------------------------------------------|
| `ErrorResponse`        | Standard HTTP error payload: `timestamp`, `status`, `error`, `message`           |
| `FieldErrorResponse`   | Extends `ErrorResponse` with a `fieldErrors` map for per-field validation errors |
| `ResponseConstants`    | Holds the shared `TIMESTAMP_FORMAT` constant (`"yyyy-MM-dd hh:mm:ss"`)           |
| `ValidationMessages`   | Shared validation message constants (blank, null, email, password rules, etc.)   |

#### Usage

Use `ErrorResponse` and `FieldErrorResponse` in global exception handlers (`@RestControllerAdvice`) to return consistent error payloads across all services:

```java

@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
    var body = new ErrorResponse(ex.getMessage(), HttpStatus.NOT_FOUND.value(), "Not Found");

    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
}
```

`CommonExceptionHandler` already handles validation failures. In custom advice, retain one error per field.

```java

@ExceptionHandler(MethodArgumentNotValidException.class)
public ResponseEntity<FieldErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
    Map<String, String> fieldErrors = new LinkedHashMap<>();
    ex.getBindingResult()
            .getFieldErrors()
            .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));

    var body = new FieldErrorResponse(fieldErrors, HttpStatus.BAD_REQUEST.value(), "Bad Request");
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
}
```

Use `ValidationMessages` constants in Bean Validation annotations to keep error messages consistent across services:

```java

@NotBlank(message = ValidationMessages.CANNOT_BE_BLANK)
@Email(message = ValidationMessages.INVALID_EMAIL)
private String email;

@Size(min = 8, max = 64, message = ValidationMessages.PASSWORD_INCORRECT_LENGTH)
@Pattern(regexp = ".*[a-z].*", message = ValidationMessages.PASSWORD_MISSING_LOWERCASE)
@Pattern(regexp = ".*[A-Z].*", message = ValidationMessages.PASSWORD_MISSING_UPPERCASE)
@Pattern(regexp = ".*\\d.*", message = ValidationMessages.PASSWORD_MISSING_DIGIT)
@Pattern(regexp = ".*[^a-zA-Z0-9].*", message = ValidationMessages.PASSWORD_MISSING_SPECIAL)
private String password;
```

## Testing

To run all library tests:

```bash
./gradlew -p libraries test
```

To run tests for a specific package:

```bash
./gradlew -p libraries :streamix-contracts-grpc:test
./gradlew -p libraries :streamix-contracts-kafka:test
./gradlew -p libraries :streamix-contracts-rabbitmq:test
./gradlew -p libraries :streamix-cryptography:test
./gradlew -p libraries :streamix-data-masking:test
./gradlew -p libraries :streamix-service-catalog:test
./gradlew -p libraries :streamix-grpc-commons:test
./gradlew -p libraries :streamix-messaging-core:test
./gradlew -p libraries :streamix-messaging-kafka:test
./gradlew -p libraries :streamix-messaging-rabbitmq:test
./gradlew -p libraries :streamix-observability:test
./gradlew -p libraries :streamix-security:test
```
