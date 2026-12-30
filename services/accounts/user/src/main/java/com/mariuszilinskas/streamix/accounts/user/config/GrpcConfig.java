package com.mariuszilinskas.streamix.accounts.user.config;

import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_SESSION;
import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;

@Configuration(proxyBeanMethods = false)
public class GrpcConfig {

    @Bean
    GrpcAccessPolicy grpcAccessPolicy() {
        return GrpcAccessPolicy.builder()
                .allow(UserServiceGrpc.getGetAuthDetailsByEmailMethod(), AUTH_IDENTITY, ACCOUNTS_SESSION)
                .allow(UserServiceGrpc.getGetAuthDetailsByUserIdMethod(), AUTH_IDENTITY, ACCOUNTS_SESSION)
                .allow(UserServiceGrpc.getGetUserMethod(), AUTH_IDENTITY, ACCOUNTS_SESSION)
                .allow(RegistrationServiceGrpc.getRegisterUserMethod(), AUTH_IDENTITY)
                .build();
    }

    @Bean
    PasswordServiceGrpc.PasswordServiceBlockingStub passwordServiceStub(StreamixGrpcChannelFactory channels) {
        return PasswordServiceGrpc.newBlockingStub(channels.get(AUTH_IDENTITY));
    }

    @Bean
    TokenServiceGrpc.TokenServiceBlockingStub tokenServiceStub(StreamixGrpcChannelFactory channels) {
        return TokenServiceGrpc.newBlockingStub(channels.get(ACCOUNTS_SESSION));
    }

}
