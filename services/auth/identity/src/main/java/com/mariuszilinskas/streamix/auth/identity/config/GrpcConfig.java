package com.mariuszilinskas.streamix.auth.identity.config;

import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.grpc.commons.client.StreamixGrpcChannelFactory;
import com.mariuszilinskas.streamix.grpc.commons.security.GrpcAccessPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_SESSION;
import static com.mariuszilinskas.streamix.catalog.StreamixService.USERS_ACCOUNT;

@Configuration(proxyBeanMethods = false)
public class GrpcConfig {

    @Bean
    GrpcAccessPolicy grpcAccessPolicy() {
        return GrpcAccessPolicy.builder()
                .allow(PasswordServiceGrpc.getVerifyPasswordMethod(), USERS_ACCOUNT)
                .build();
    }

    @Bean
    UserServiceGrpc.UserServiceBlockingStub userServiceStub(StreamixGrpcChannelFactory channels) {
        return UserServiceGrpc.newBlockingStub(channels.get(USERS_ACCOUNT));
    }

    @Bean
    RegistrationServiceGrpc.RegistrationServiceBlockingStub registrationServiceStub(
            StreamixGrpcChannelFactory channels
    ) {
        return RegistrationServiceGrpc.newBlockingStub(channels.get(USERS_ACCOUNT));
    }

    @Bean
    TokenServiceGrpc.TokenServiceBlockingStub tokenServiceStub(StreamixGrpcChannelFactory channels) {
        return TokenServiceGrpc.newBlockingStub(channels.get(AUTH_SESSION));
    }

}
