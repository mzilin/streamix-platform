package com.mariuszilinskas.streamix.security.config;

import com.mariuszilinskas.streamix.security.filter.HttpApiKeyFilter;
import com.mariuszilinskas.streamix.security.filter.RoleAuthenticationFilter;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.web.SecurityFilterChain;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixSecurityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    SecurityAutoConfiguration.class,
                    ServletWebSecurityAutoConfiguration.class,
                    StreamixApiKeyAutoConfiguration.class,
                    StreamixSecurityAutoConfiguration.class
            ))
            .withPropertyValues(
                    "spring.application.name=auth-identity",
                    "streamix.security.inbound-keys.infra-gateway=gateway-test"
            );

    @Test
    void registersApiKeyServicesAndServletFilter() {
        // Act & Assert
        contextRunner.run(context -> assertThat(context)
                .hasSingleBean(HttpApiKeyFilter.class)
                .hasSingleBean(InboundApiKeyServiceImpl.class)
                .hasSingleBean(OutboundApiKeyServiceImpl.class));
    }

    @Test
    void rejectsUnregisteredApplicationName() {
        // Act & Assert
        contextRunner.withPropertyValues("spring.application.name=unknown")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void servletRejectsBlankInboundKey() {
        // Act & Assert
        contextRunner.withPropertyValues("streamix.security.inbound-keys.infra-gateway=")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void outboundOnlyCallerDoesNotRequireInboundKeysOrServletFilters() {
        // Act & Assert
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        StreamixApiKeyAutoConfiguration.class,
                        StreamixSecurityAutoConfiguration.class
                ))
                .withPropertyValues(
                        "spring.application.name=infra-gateway",
                        "streamix.security.outbound-keys.auth-identity=auth-test"
                )
                .run(context -> {
                    assertThat(context).doesNotHaveBean(HttpApiKeyFilter.class);
                    var keys = context.getBean(OutboundApiKeyServiceImpl.class);
                    assertThat(keys.getApiKey(AUTH_IDENTITY)).isEqualTo("auth-test");
                });
    }

    @Test
    void respectsCustomFiltersAndKeyServices() {
        // Act & Assert
        contextRunner
                .withBean(HttpApiKeyFilter.class, () -> mock(HttpApiKeyFilter.class))
                .withBean(InboundApiKeyService.class, () -> mock(InboundApiKeyService.class))
                .withBean(OutboundApiKeyServiceImpl.class,
                        () -> mock(OutboundApiKeyServiceImpl.class))
                .run(context -> assertThat(context)
                        .hasSingleBean(InboundApiKeyService.class)
                        .hasSingleBean(OutboundApiKeyServiceImpl.class)
                        .hasSingleBean(HttpApiKeyFilter.class));
    }

    @Test
    void registersRoleAuthenticationFilter() {
        // Act & Assert
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(RoleAuthenticationFilter.class));
    }

    @Test
    void doesNotRegisterRoleAuthenticationFilterWhenBeanAlreadyExists() {
        // Act & Assert
        contextRunner
                .withBean(RoleAuthenticationFilter.class, RoleAuthenticationFilter::new)
                .run(context -> assertThat(context).hasSingleBean(RoleAuthenticationFilter.class));
    }

    @Test
    void registersSecurityFilterChainWhenSpringSecurityIsPresent() {
        // Act & Assert
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(SecurityFilterChain.class));
    }

    @Test
    void doesNotRegisterSecurityFilterChainWhenBeanAlreadyExists() {
        // Act & Assert
        contextRunner
                .withBean(SecurityFilterChain.class, () -> mock(SecurityFilterChain.class))
                .run(context -> assertThat(context).hasSingleBean(SecurityFilterChain.class));
    }

}
