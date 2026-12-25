package com.mariuszilinskas.streamix.auth.session.config;

import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static com.mariuszilinskas.streamix.catalog.StreamixService.USERS_ACCOUNT;

@Configuration(proxyBeanMethods = false)
public class GrpcConfig {

    @Bean
    GrpcAccessPolicy grpcAccessPolicy() {
        return GrpcAccessPolicy.builder()
                .allow(TokenServiceGrpc.getIssueTokensMethod(), AUTH_IDENTITY)
                .build();
    }

    @Bean
    UserServiceGrpc.UserServiceBlockingStub userServiceStub(StreamixGrpcChannelFactory channels) {
        return UserServiceGrpc.newBlockingStub(channels.get(USERS_ACCOUNT));
    }

}
