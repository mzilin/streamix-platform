package com.mariuszilinskas.streamix.grpc.commons.config;

import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.discovery.DiscoveryClientNameResolverProvider;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyServerInterceptor;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import com.mariuszilinskas.streamix.observability.grpc.GrpcClientInterceptor;
import com.mariuszilinskas.streamix.observability.grpc.GrpcServerInterceptor;
import com.mariuszilinskas.streamix.security.config.StreamixApiKeyAutoConfiguration;
import io.grpc.Channel;
import io.grpc.ManagedChannel;
import io.grpc.MethodDescriptor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.grpc.client.autoconfigure.GrpcChannelFactoryCustomizer;
import org.springframework.boot.grpc.client.autoconfigure.GrpcClientProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.grpc.client.ChannelBuilderOptions;
import org.springframework.grpc.client.DefaultGrpcChannelFactory;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.grpc.client.VirtualTargets;
import org.springframework.grpc.client.interceptor.DefaultDeadlineSetupClientInterceptor;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.grpc.server.GrpcServerFactory;

import java.util.Map;

import static com.mariuszilinskas.streamix.catalog.StreamixService.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StreamixGrpcAutoConfigurationTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner().withConfiguration(
            AutoConfigurations.of(
                    GrpcCommonsAutoConfiguration.class,
                    StreamixGrpcClientAutoConfiguration.class,
                    StreamixGrpcServerAutoConfiguration.class));

    @Test
    void noTransportRequiresNoCredentials() {
        // Act & Assert
        context.run(
                app -> assertThat(app).doesNotHaveBean(StreamixGrpcChannelFactory.class)
                        .doesNotHaveBean(GrpcApiKeyServerInterceptor.class));
    }

    @Test
    void respectsCustomFactoryAndServerInterceptor() {
        // Arrange
        var channels = new StreamixGrpcChannelFactory(Map.of());

        // Act & Assert
        context.withBean(GrpcChannelFactory.class, () -> mock(GrpcChannelFactory.class))
                .withBean(StreamixGrpcChannelFactory.class, () -> channels)
                .withBean(GrpcServerFactory.class, () -> mock(GrpcServerFactory.class))
                .withBean(GrpcApiKeyServerInterceptor.class, () -> mock(GrpcApiKeyServerInterceptor.class))
                .run(
                        app -> assertThat(app).hasSingleBean(StreamixGrpcChannelFactory.class)
                                .doesNotHaveBean("streamixGrpcTargetCustomizer")
                                .doesNotHaveBean("streamixGrpcServerObservability")
                                .hasSingleBean(GrpcApiKeyServerInterceptor.class));
    }

    @Test
    void clientReusesOneChannelAndInstallsInterceptorsInOrder() {
        // Arrange
        var factory = mock(GrpcChannelFactory.class);
        var channel = mock(ManagedChannel.class);
        when(factory.createChannel(eq("accounts-user"), any())).thenReturn(channel);

        // Act & Assert
        client(factory, "static://localhost:9110", "account-test").withBean(Channel.class, () -> mock(Channel.class))
                .run(app -> {
                    var channels = app.getBean(StreamixGrpcChannelFactory.class);
                    verifyNoInteractions(factory);
                    var first = channels.get(ACCOUNTS_USER);
                    assertThat(first).isSameAs(channel);
                    assertThat(channels.get(ACCOUNTS_USER)).isSameAs(first);
                    assertThatThrownBy(() -> channels.get(ACCOUNTS_SESSION)).isInstanceOf(IllegalStateException.class);
                    var options = ArgumentCaptor.forClass(ChannelBuilderOptions.class);
                    verify(factory).createChannel(eq("accounts-user"), options.capture());
                    var interceptors = options.getValue().interceptors();
                    assertThat(interceptors).hasSize(3);
                    assertThat(interceptors.get(0)).isInstanceOf(GrpcClientInterceptor.class);
                    assertThat(interceptors.get(1)).isInstanceOf(GrpcApiKeyClientInterceptor.class);
                    assertThat(interceptors.get(2)).isInstanceOf(DefaultDeadlineSetupClientInterceptor.class);
                });
    }

    @Test
    void keepsNamedChannelSettingsWhenDiscoveryTargetIsOmitted() {
        // Arrange
        var factory = mock(GrpcChannelFactory.class);
        var channel = mock(ManagedChannel.class);
        when(factory.createChannel(eq("accounts-user"), any())).thenReturn(channel);

        // Act & Assert
        client(factory, null, "account-test").withBean(
                DiscoveryClientNameResolverProvider.class,
                () -> mock(DiscoveryClientNameResolverProvider.class)).run(app -> {
                    var config = app.getBean(GrpcClientProperties.class).getChannel().get("accounts-user");
                    assertThat(config.getSsl().getBundle()).isEqualTo("account-tls");
                    var networkFactory = mock(DefaultGrpcChannelFactory.class);
                    app.getBean(GrpcChannelFactoryCustomizer.class).customize(networkFactory);
                    var targets = ArgumentCaptor.forClass(VirtualTargets.class);
                    verify(networkFactory).setVirtualTargets(targets.capture());
                    assertThat(targets.getValue().getTarget("accounts-user")).isEqualTo("discovery:///accounts-user");
                    assertThat(config.getTarget()).isEqualTo(new GrpcClientProperties.Channel().getTarget());
                    verifyNoInteractions(factory);
                    assertThat(app.getBean(StreamixGrpcChannelFactory.class).get(ACCOUNTS_USER)).isSameAs(channel);
                    verify(factory).createChannel(eq("accounts-user"), any());
                });
    }

    @Test
    void rejectsMisroutedChannelsAndUnresolvedCredentialsBeforeOpeningChannels() {
        // Arrange
        var factory = mock(GrpcChannelFactory.class);

        // Act & Assert
        client(factory, "discovery:///accounts-session", "account-test").run(app -> assertThat(app).hasFailed());
        client(factory, "static://localhost:9110", "${UNSET}").run(app -> assertThat(app).hasFailed());

        // Assert
        verifyNoInteractions(factory);
    }

    private ApplicationContextRunner client(GrpcChannelFactory factory, String uri, String key) {
        var runner = context.withConfiguration(AutoConfigurations.of(StreamixApiKeyAutoConfiguration.class))
                .withPropertyValues(
                        "spring.application.name=accounts-session",
                        "streamix.security.outbound-keys.accounts-user=" + key,
                        "spring.profiles.active=test",
                        "spring.grpc.client.channel.accounts-user.ssl.bundle=account-tls")
                .withBean(GrpcChannelFactory.class, () -> factory)
                .withBean(GrpcClientInterceptor.class, GrpcClientInterceptor::new);
        return uri == null
                ? runner
                : runner.withPropertyValues("spring.grpc.client.channel.accounts-user.target=" + uri);
    }

    @Test
    void requiresPolicyAndInboundKeysButAllowsExplicitGatewayAccess() {
        // Arrange
        var method = mock(MethodDescriptor.class);
        when(method.getFullMethodName()).thenReturn("test.Example/Read");

        // Act
        var policy = GrpcAccessPolicy.builder().allow(method, CORE_GATEWAY).build();

        // Assert
        assertThat(policy.callersByMethod().get("test.Example/Read")).containsExactly("core-gateway");

        // Arrange
        var server = context.withConfiguration(AutoConfigurations.of(StreamixApiKeyAutoConfiguration.class))
                .withPropertyValues("spring.application.name=accounts-user")
                .withBean(GrpcServerFactory.class, () -> mock(GrpcServerFactory.class))
                .withBean(GrpcServerInterceptor.class, () -> new GrpcServerInterceptor("accounts-user", "test"));
        String gatewayKey = "streamix.security.inbound-keys.core-gateway=gateway-test";

        // Act & Assert
        server.withPropertyValues(gatewayKey).run(app -> assertThat(app).hasFailed());
        server.withBean(GrpcAccessPolicy.class, () -> policy)
                .withPropertyValues("streamix.security.outbound-keys.accounts-user=users-test")
                .run(app -> assertThat(app).hasFailed());
        server.withBean(GrpcAccessPolicy.class, () -> policy).withPropertyValues(gatewayKey).run(app -> {
            assertThat(app).hasSingleBean(GrpcApiKeyServerInterceptor.class);
            assertThat(app.getBeansWithAnnotation(GlobalServerInterceptor.class)).containsOnlyKeys(
                    "grpcApiKeyServerInterceptor",
                    "streamixGrpcServerObservability");
        });
    }

}
