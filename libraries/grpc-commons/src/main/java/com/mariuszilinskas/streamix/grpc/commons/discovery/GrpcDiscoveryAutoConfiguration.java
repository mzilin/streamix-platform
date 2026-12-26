package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.NameResolverRegistry;
import org.springframework.cloud.client.discovery.composite.CompositeDiscoveryClientAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.grpc.client.GrpcChannelFactory;

@AutoConfiguration(
        after = CompositeDiscoveryClientAutoConfiguration.class,
        afterName = "org.springframework.boot.grpc.client.autoconfigure.GrpcClientAutoConfiguration"
)
@ConditionalOnClass({DiscoveryClient.class, NameResolverRegistry.class, GrpcChannelFactory.class})
@ConditionalOnBean({DiscoveryClient.class, GrpcChannelFactory.class})
public class GrpcDiscoveryAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public DiscoveryClientNameResolverProvider discoveryClientNameResolverProvider(
            DiscoveryClient discoveryClient
    ) {
        var provider = new DiscoveryClientNameResolverProvider(discoveryClient);
        NameResolverRegistry.getDefaultRegistry().register(provider);
        return provider;
    }

}
