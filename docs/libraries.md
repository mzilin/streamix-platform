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

The `libraries/` directory is a Gradle multi-project build for shared Streamix code and contracts. In the consuming application's `settings.gradle`, use `includeBuild` with the relative path to `libraries/` so Gradle resolves the modules from the same checkout. Add the required dependencies to the application's `build.gradle`.

## Packages

### streamix-contracts-grpc

Shared library that generates gRPC service stubs and message types from the Streamix Protobuf contracts. Services use the generated types on both sides of each RPC.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-grpc:1.0.1'
```

Use the [Protobuf definitions](../libraries/contracts/grpc/src/main/proto/) to find the generated stubs and message types. See [streamix-grpc-commons](#streamix-grpc-commons) for channel and stub wiring.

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

Use the [Avro schemas](../libraries/contracts/kafka/src/main/avro/) to find the event definitions.

#### Usage

Use the generated classes directly when building or consuming Kafka messages. The generated API uses `UUID` for IDs and `Instant` for timestamps.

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

No auto-configuration. The library exposes Java records only; exchange, queue and binding configuration is the service's responsibility.

Use the [Java records](../libraries/contracts/rabbitmq/src/main/java/) as the JSON contracts. The records are serialized via Jackson.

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

Register your own `FieldEncryptionService`, `DeterministicHashService` or `KmsClient` bean to replace the corresponding default.

---

### streamix-data-masking

Shared library that provides PII-safe masking for use in logs and audit trails. Exposes a single `MaskingService` bean with well-defined masking strategies, and a `Loggable` interface that lets DTOs define their own safe log representation.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-data-masking:1.0.1'
```

No `@EnableXxx` annotation is required. `MaskingService` is registered automatically on startup.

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

Register your own `MaskingService` bean to replace the default.

---

### streamix-service-catalog

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-service-catalog:1.0.1'
```

Use the declared ID from `StreamixService` for discovery. Use the enum name when configuring a gateway route target.

Add new IDs to the [service catalog](../libraries/service-catalog/) in the same change as any consumers that reference them.

### streamix-grpc-commons

Use `streamix-grpc-commons` with the Spring Boot gRPC starters for the transports the application needs. Generated stubs belong to `streamix-contracts-grpc`.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-grpc-commons:1.0.1'
```

#### Configuration

Configure inbound and outbound API keys as described in [streamix-security](#streamix-security).

Declare the service's own policy and stub beans in its configuration. This example shows how to allow a caller for an RPC and create an outbound stub.

```java
@Bean
GrpcAccessPolicy grpcAccessPolicy() {
    return GrpcAccessPolicy.builder()
            .allow(
                    UserServiceGrpc.getGetAuthDetailsByUserIdMethod(),
                    StreamixService.ACCOUNTS_SESSION)
            .build();
}

@Bean
TokenServiceGrpc.TokenServiceBlockingStub tokenServiceStub(StreamixGrpcChannelFactory channels) {
    return TokenServiceGrpc.newBlockingStub(channels.get(StreamixService.ACCOUNTS_SESSION));
}
```

Use plain `@GrpcService`. Server configuration requires a policy bean and at least one configured inbound key. Allow each caller explicitly for each RPC it needs.

Use `StreamixGrpcChannelFactory` with the destination's catalog entry. Set `streamix.grpc.deadline-ms` to override the default deadline. An explicit call deadline takes precedence.

#### Discovery resolver

Configure `spring.grpc.client.channel.<id>` only for overrides. TLS and other channel settings can omit `target` to keep catalog discovery.

Advertise the gRPC server port in Eureka.

```yaml
eureka:
  instance:
    metadata-map:
      "[gRPC_port]": ${spring.grpc.server.port}
```

Static addresses and plaintext are for local development only.

---

### streamix-messaging-core

The Kafka and RabbitMQ transport modules below expose all core types transitively. Each service must instantiate and schedule its own `OutboxRelayTemplate`.

#### Database migration

Before defining your event entity, create the `outbox_events` table. Use this [Flyway migration](../services/accounts/user/src/main/resources/db/migration/V3__create_outbox_tables_and_indexes.sql) as an example. Use your service's PostgreSQL schema name and choose the migration version for your service.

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
```

Configure optional relay settings through [`OutboxRelayProperties`](../libraries/messaging/core/src/main/java/com/mariuszilinskas/streamix/messaging/properties/OutboxRelayProperties.java).

Delivery is **at least once**, so consumers must be idempotent. Save outbox events in the same transaction as the business change.
---

### streamix-messaging-kafka

Kafka-specific implementation of the outbox pattern. Depends on `streamix-messaging-core` and exposes all core types transitively.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-kafka:1.0.1'
```

Add the Spring Boot Kafka starter and configure the Kafka producer. Provide a `KafkaAvroSerializer` for the outbox service and use `kafkaTemplate` when enabling the shared listener configuration.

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
myOutboxService.save(aggregateId, eventType, topic, kafkaPayload);
```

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

Add the Spring Boot AMQP starter and configure the RabbitMQ connection.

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

Add both transport artifacts and define two separate outbox services. Inject them independently. Both participate in the same caller-managed database transaction.

---

### streamix-observability

Shared library that propagates `correlation_id` and `user_id` through MDC (Mapped Diagnostic Context) across all transport layers — HTTP, gRPC, RabbitMQ, Kafka and async threads.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-observability:1.0.1'
```

The shared Kafka listener factory attaches the consumer interceptor when available. With a custom Kafka factory, register it as a record interceptor. Attach the RabbitMQ consumer interceptor to the listener container's advice chain.

Set `spring.application.name` to the service's catalog ID and activate the appropriate Spring profile.

#### Overriding a bean

Provide a bean of the same type to replace a default filter, interceptor, post-processor or task decorator.

---

### streamix-security

Shared library that enforces API key authentication for inbound requests and provides a service for attaching API keys to outbound requests across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-security:1.0.1'
```

Set `spring.application.name` to the service's catalog ID. Configure `inbound-keys` by caller ID and `outbound-keys` by destination ID. Use exact catalog IDs. The sender's entry for the destination must match the receiver's entry for the sender. The following example shows a service that accepts requests from the gateway and calls another service.

```yaml
spring:
  application:
    name: accounts-profile
streamix:
  security:
    inbound-keys:
      core-gateway: ${GATEWAY_PROFILE_API_KEY}
    outbound-keys:
      accounts-user: ${PROFILE_USER_API_KEY}
```

For an outbound HTTP request, inject `OutboundApiKeyService` and apply the key for the destination.

```java
.headers(headers -> keys.apply(StreamixService.ACCOUNTS_USER, headers))
```

`apply` replaces both `X-Service-Name` and `X-API-Key`.

Configure web security in reactive applications. For gRPC method permissions, see [streamix-grpc-commons](#streamix-grpc-commons).

Callers sharing a secret can claim each other's IDs wherever that secret is accepted. Rotate with all holders. Never log keys or put them in discovery metadata.

---

### streamix-web-commons

Shared library that provides standardized HTTP error response DTOs, validation message constants and utilities for consistent error handling across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-web-commons:1.0.1'
```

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

Use `ValidationMessages` constants in Bean Validation annotations to keep error messages consistent across services:

```java
@NotBlank(message = ValidationMessages.CANNOT_BE_BLANK)
@Email(message = ValidationMessages.INVALID_EMAIL)
private String email;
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
