package com.mariuszilinskas.streamix.users.account.grpc;

import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.users.account.service.RegistrationService;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.service.GrpcService;

import java.util.UUID;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class RegistrationGrpcService
        extends RegistrationServiceGrpc.RegistrationServiceImplBase {

    private final Validator validator;
    private final RegistrationService registrationService;
    private final UserService userService;

    @Override
    public void registerUser(
            RegisterUserRequest request, StreamObserver<RegisterUserResponse> responseObserver
    ) {
        if (request.getRegistrationId().isBlank() || request.getEmail().isBlank()
                || request.getFirstName().isBlank() || request.getLastName().isBlank()
                || request.getCountry().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("All fields are required")
                            .asRuntimeException()
            );
            return;
        }

        UUID registrationId;
        try {
            registrationId = UUID.fromString(request.getRegistrationId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid registration_id format")
                            .asRuntimeException()
            );
            return;
        }

        try {
            var internalRequest = new InternalRegistrationRequest(
                    registrationId,
                    request.getFirstName(),
                    request.getLastName(),
                    request.getEmail(),
                    request.getCountry()
            );
            if (!validator.validate(internalRequest).isEmpty()) {
                responseObserver.onError(Status.INVALID_ARGUMENT.asRuntimeException());
                return;
            }
            var result = registrationService.registerUser(internalRequest);
            UUID userId = result.response().userId();

            UserResponse user = userService.getUser(userId);
            var response = RegisterUserResponse.newBuilder()
                    .setUserId(userId.toString())
                    .setEmail(user.email())
                    .setFirstName(user.firstName())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (RegistrationConflictException e) {
            responseObserver.onError(
                    Status.ALREADY_EXISTS.withDescription("A user with this email already exists")
                            .asRuntimeException()
            );
        } catch (Exception e) {
            log.error("Unexpected error during user registration", e);
            responseObserver.onError(Status.INTERNAL.asRuntimeException());
        }
    }
}
