package com.mariuszilinskas.streamix.accounts.user.config;

import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_SESSION;

@Configuration(proxyBeanMethods = false)
public class GrpcConfig {

    @Bean
    GrpcAccessPolicy grpcAccessPolicy() {
        return GrpcAccessPolicy.builder()
                .allow(UserServiceGrpc.getGetAuthDetailsByEmailMethod(), ACCOUNTS_SESSION)
                .allow(UserServiceGrpc.getGetAuthDetailsByUserIdMethod(), ACCOUNTS_SESSION)
                .build();
    }

    @Bean
    TokenServiceGrpc.TokenServiceBlockingStub tokenServiceStub(StreamixGrpcChannelFactory channels) {
        return TokenServiceGrpc.newBlockingStub(channels.get(ACCOUNTS_SESSION));
    }

}
