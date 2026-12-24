package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InboundApiKeyServiceImplTest {

    private static final String SERVICE_NAME = "infra-gateway";
    private static final String VALID_KEY = "inbound-secret";

    private final SecurityProperties properties = new SecurityProperties(
            Map.of(SERVICE_NAME, VALID_KEY, "users-account", "users-key"), null
    );
    private final InboundApiKeyServiceImpl service =
            new InboundApiKeyServiceImpl(properties);

    @Test
    void requiresTheConfiguredKeyForTheDeclaredCaller() {
        assertThat(service.isValidApiKey("users-account", VALID_KEY)).isFalse();
        assertThat(service.isValidApiKey("auth-session", VALID_KEY)).isFalse();
        assertThat(service.isValidApiKey("users-account", "users-key")).isTrue();
    }

    @Test
    void acceptsExplicitlySharedKeys() {
        // Arrange
        var shared = new SecurityProperties(
                Map.of(SERVICE_NAME, VALID_KEY, "users-account", VALID_KEY), null
        );
        var inbound = new InboundApiKeyServiceImpl(shared);

        // Act & Assert
        assertThat(inbound.isValidApiKey(SERVICE_NAME, VALID_KEY)).isTrue();
        assertThat(inbound.isValidApiKey("users-account", VALID_KEY)).isTrue();
    }

    @Test
    void returnsTrueWhenKeyIsValid() {
        assertThat(service.isValidApiKey(SERVICE_NAME, VALID_KEY)).isTrue();
    }

    @Test
    void returnsFalseWhenKeyIsWrong() {
        assertThat(service.isValidApiKey(SERVICE_NAME, "wrong-key")).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsNotConfigured() {
        assertThat(service.isValidApiKey("unknown-service", VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsNull() {
        assertThat(service.isValidApiKey(null, VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsBlank() {
        assertThat(service.isValidApiKey("   ", VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenProvidedKeyIsNull() {
        assertThat(service.isValidApiKey(SERVICE_NAME, null)).isFalse();
    }

    @Test
    void returnsFalseWhenProvidedKeyIsBlank() {
        assertThat(service.isValidApiKey(SERVICE_NAME, "   ")).isFalse();
    }

    @Test
    void outboundKeysCannotReplaceInboundKeys() {
        // Arrange
        var outbound = new SecurityProperties(null, Map.of("users-account", "users-key"));

        // Act & Assert
        assertThatThrownBy(() -> new InboundApiKeyServiceImpl(outbound))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("inbound");
    }
}
