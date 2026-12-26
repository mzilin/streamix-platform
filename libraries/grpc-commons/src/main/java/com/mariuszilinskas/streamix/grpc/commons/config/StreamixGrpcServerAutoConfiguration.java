package com.mariuszilinskas.streamix.grpc.commons.config;

import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyServerInterceptor;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import com.mariuszilinskas.streamix.observability.grpc.GrpcServerInterceptor;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import io.grpc.ServerInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.grpc.server.GrpcServerFactory;

@AutoConfiguration(
        afterName = "org.springframework.boot.grpc.server.autoconfigure.GrpcServerAutoConfiguration"
)
@ConditionalOnClass({GlobalServerInterceptor.class, GrpcServerFactory.class})
@ConditionalOnProperty(name = "spring.grpc.server.enabled", matchIfMissing = true)
@ConditionalOnBean(GrpcServerFactory.class)
@ConditionalOnMissingBean(GrpcApiKeyServerInterceptor.class)
public class StreamixGrpcServerAutoConfiguration {

    @Bean
    @GlobalServerInterceptor
    @Order(1)
    GrpcApiKeyServerInterceptor grpcApiKeyServerInterceptor(
            GrpcAccessPolicy policy, InboundApiKeyService inbound
    ) {
        return new GrpcApiKeyServerInterceptor(inbound, policy.callersByMethod());
    }

    @Bean
    @GlobalServerInterceptor
    @Order(2)
    ServerInterceptor streamixGrpcServerObservability(GrpcServerInterceptor observability) {
        return observability::interceptCall;
    }
}
