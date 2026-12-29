package com.mariuszilinskas.streamix.grpc.commons.config;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.discovery.DiscoveryClientNameResolverProvider;
import com.mariuszilinskas.streamix.grpc.commons.discovery.GrpcDiscoveryAutoConfiguration;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.grpc.commons.properties.GrpcProperties;
import com.mariuszilinskas.streamix.observability.grpc.GrpcClientInterceptor;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.grpc.client.autoconfigure.GrpcChannelFactoryCustomizer;
import org.springframework.boot.grpc.client.autoconfigure.GrpcClientProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.grpc.client.ChannelBuilderOptions;
import org.springframework.grpc.client.DefaultGrpcChannelFactory;
import org.springframework.grpc.client.GrpcChannelFactory;
import org.springframework.grpc.client.InProcessGrpcChannelFactory;
import org.springframework.grpc.client.VirtualTargets;
import org.springframework.grpc.client.interceptor.DefaultDeadlineSetupClientInterceptor;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@AutoConfiguration(
        after = GrpcDiscoveryAutoConfiguration.class,
        afterName = {
                "org.springframework.boot.grpc.client.autoconfigure.GrpcClientAutoConfiguration",
                "org.springframework.boot.grpc.client.autoconfigure.CompositeChannelFactoryAutoConfiguration"}
)
@ConditionalOnClass({GrpcClientProperties.class, GrpcChannelFactory.class})
@ConditionalOnProperty(name = "spring.grpc.client.enabled", matchIfMissing = true)
@ConditionalOnBean(GrpcChannelFactory.class)
@ConditionalOnMissingBean(StreamixGrpcChannelFactory.class)
@EnableConfigurationProperties(GrpcClientProperties.class)
public class StreamixGrpcClientAutoConfiguration {

    @Bean
    StreamixGrpcTargets streamixGrpcTargets(GrpcClientProperties clients, Environment environment) {
        var binder = Binder.get(environment);
        boolean local = environment.acceptsProfiles(Profiles.of("dev", "local", "ci", "test"));
        var addresses = new HashMap<String, String>();
        for (String id : clients.getChannel().keySet()) {
            if (StreamixService.isKnownId(id)) {
                addresses.put(id, configuredAddress(id, binder, local));
            }
        }
        return new StreamixGrpcTargets(Map.copyOf(addresses), clients, environment);
    }

    @Bean
    GrpcChannelFactoryCustomizer streamixGrpcTargetCustomizer(StreamixGrpcTargets targets) {
        return factory -> {
            if (factory instanceof DefaultGrpcChannelFactory<?> networkFactory
                    && !(factory instanceof InProcessGrpcChannelFactory)) {
                networkFactory.setVirtualTargets(targets);
            }
        };
    }

    @Bean
    StreamixGrpcChannelFactory streamixGrpcChannelFactory(
            StreamixGrpcTargets targets,
            GrpcProperties grpc,
            OutboundApiKeyService keys,
            GrpcClientInterceptor observability,
            Optional<DiscoveryClientNameResolverProvider> discovery,
            GrpcChannelFactory factory
    ) {
        var deadline = new DefaultDeadlineSetupClientInterceptor(Duration.ofMillis(grpc.deadlineMs()));
        boolean discoveryAvailable = discovery.isPresent();
        targets.addresses().forEach((id, address) -> {
            requireDiscovery(id, address, discoveryAvailable);
            keys.getApiKey(StreamixService.fromId(id));
        });

        return new StreamixGrpcChannelFactory(target -> {
            String id = target.id();
            boolean named = targets.addresses().containsKey(id);
            String address = targets.addresses().getOrDefault(id, discoveryAddress(id));
            requireDiscovery(id, address, discoveryAvailable);
            var authentication = new GrpcApiKeyClientInterceptor(target, keys);
            var options = ChannelBuilderOptions.defaults()
                    .withInterceptors(List.of(observability, authentication, deadline));
            return factory.createChannel(named ? id : address, options);
        });
    }

    private static String configuredAddress(String id, Binder binder, boolean local) {
        String discovery = discoveryAddress(id);
        String property = "spring.grpc.client.channel." + id + ".target";
        String address = binder.bind(property, String.class).orElse(discovery);
        if (discovery.equals(address)) {
            return address;
        }
        if (local && address.startsWith("static://")) {
            URI uri = URI.create(address);
            if (uri.getHost() != null && uri.getPort() > 0 && uri.getPort() <= 65535 && uri.getUserInfo() == null && uri
                    .getPath()
                    .isEmpty() && uri.getQuery() == null && uri.getFragment() == null) {
                return uri.getRawAuthority();
            }
        }
        throw new IllegalStateException("Invalid gRPC target for " + id);
    }

    private static String discoveryAddress(String id) {
        return "discovery:///" + id;
    }

    private static void requireDiscovery(String id, String address, boolean available) {
        if (!available && discoveryAddress(id).equals(address)) {
            throw new IllegalStateException("Missing discovery provider for " + id);
        }
    }

    private record StreamixGrpcTargets(
            Map<String, String> addresses,
            GrpcClientProperties clients,
            Environment environment
    ) implements VirtualTargets {

        @Override
        public String getTarget(String name) {
            String address = addresses.get(name);
            if (address != null) {
                return address;
            }
            // Preserve Boot's target lookup and normalization for unrelated channels.
            var channel = clients.getChannel().get(name);
            String target = channel == null ? VirtualTargets.DEFAULT.getTarget(name) : channel.getTarget();
            target = environment.resolvePlaceholders(target);
            if (channel == null && !target.contains(":/")) {
                return target;
            }
            if (target.startsWith("static:") || target.startsWith("tcp:")) {
                return target.substring(target.indexOf(':') + 1).replaceFirst("^/*", "");
            }
            return target;
        }

    }

}
