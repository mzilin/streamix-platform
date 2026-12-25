package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.exception.AccountServiceUnavailableException;
import com.mariuszilinskas.streamix.auth.identity.exception.DuplicateRegistrationException;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.web.exception.DownstreamServiceException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

import static com.mariuszilinskas.streamix.catalog.StreamixService.USERS_ACCOUNT;

@Slf4j
@Component
@RequiredArgsConstructor
public class RegistrationGrpcClient {

    private final RegistrationServiceGrpc.RegistrationServiceBlockingStub stub;

    public AccountRegistrationResponse registerUser(AccountRegistrationRequest request) {
        try {
            RegisterUserRequest grpcRequest = RegisterUserRequest.newBuilder()
                    .setRegistrationId(request.registrationId().toString())
                    .setFirstName(request.firstName())
                    .setLastName(request.lastName())
                    .setEmail(request.email())
                    .setCountry(request.country())
                    .build();
            RegisterUserResponse response = stub.registerUser(grpcRequest);
            return new AccountRegistrationResponse(
                    UUID.fromString(response.getUserId()),
                    response.getEmail(),
                    response.getFirstName()
            );
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.ALREADY_EXISTS) {
                throw new DuplicateRegistrationException();
            }
            if (ex.getStatus().getCode() == Status.Code.UNAUTHENTICATED
                    || ex.getStatus().getCode() == Status.Code.PERMISSION_DENIED) {
                log.error("gRPC registration rejected with {}",
                        ex.getStatus().getCode());
                throw new DownstreamServiceException(USERS_ACCOUNT.id(), ex);
            }
            log.error("gRPC registration failed, status: {}", ex.getStatus().getCode(), ex);
            throw new AccountServiceUnavailableException(ex);
        }
    }

}
