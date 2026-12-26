package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import java.util.Map;

import static com.mariuszilinskas.streamix.catalog.StreamixService.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboundApiKeyServiceTest {

    private final SecurityProperties properties = new SecurityProperties(
            null,
            Map.of(
                    "auth-identity",
                    "auth-test",
                    "auth-session",
                    "auth-test",
                    "accounts-user",
                    "users-test",
                    "accounts-profile",
                    "profile-test"
            )
    );
    private final OutboundApiKeyService service = new OutboundApiKeyServiceImpl(AUTH_IDENTITY, properties);

    @Test
    void usesExactDestinationForGatewayAndServiceCalls() {
        // Arrange
        var gateway = new OutboundApiKeyServiceImpl(CORE_GATEWAY, properties);

        // Act & Assert
        assertThat(service.getApiKey(ACCOUNTS_USER)).isEqualTo("users-test");
        assertThat(service.getApiKey("accounts-profile")).isEqualTo("profile-test");
        assertThat(gateway.getApiKey(ACCOUNTS_PROFILE)).isEqualTo("profile-test");
        assertThat(service.getApiKey(AUTH_SESSION)).isEqualTo("auth-test");
        assertThat(gateway.getApiKey(AUTH_IDENTITY)).isEqualTo("auth-test");
    }

    @Test
    void replacesBothHttpHeaders() {
        // Arrange
        var headers = new HttpHeaders();
        headers.add("X-Service-Name", "core-gateway");
        headers.add("X-API-Key", "untrusted");
        headers.add("X-API-Key", "duplicate");

        // Act
        service.apply("accounts-user", headers);

        // Assert
        assertThat(headers.get("X-Service-Name")).containsExactly("auth-identity");
        assertThat(headers.get("X-API-Key")).containsExactly("users-test");
    }

    @Test
    void neverFallsBackToAnotherKey() {
        // Act & Assert
        assertThatThrownBy(() -> service.getApiKey("unknown")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.getApiKey(BILLING_SUBSCRIPTIONS)).isInstanceOf(IllegalStateException.class);
        for (String invalid : new String[]{"", "  ", "${UNSET}"}) {
            var outbound = Map.of("auth-identity", invalid);
            assertThatThrownBy(() -> new SecurityProperties(null, outbound)).isInstanceOf(IllegalStateException.class);
        }
        assertThat(properties.toString()).doesNotContain("users-test", "auth-test");
    }
}
