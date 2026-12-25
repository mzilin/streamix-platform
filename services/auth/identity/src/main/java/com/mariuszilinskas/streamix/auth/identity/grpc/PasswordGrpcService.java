package com.mariuszilinskas.streamix.auth.identity.grpc;

import com.google.protobuf.Empty;
import com.mariuszilinskas.streamix.auth.identity.dto.PasswordVerificationRequest;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.service.PasswordService;
import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.VerifyPasswordRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.service.GrpcService;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.CANNOT_BE_BLANK;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class PasswordGrpcService extends PasswordServiceGrpc.PasswordServiceImplBase {

    private final PasswordService passwordService;

    @Override
    public void verifyPassword(
            VerifyPasswordRequest request, StreamObserver<Empty> responseObserver
    ) {
        if (request.getUserId().isBlank() || request.getPassword().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("user_id and password" + CANNOT_BE_BLANK)
                            .asRuntimeException()
            );
            return;
        }

        UUID userId;
        try {
            userId = UUID.fromString(request.getUserId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid user_id format")
                            .asRuntimeException()
            );
            return;
        }

        try {
            var verification = new PasswordVerificationRequest(userId, request.getPassword());
            passwordService.verifyPassword(verification);
            responseObserver.onNext(Empty.getDefaultInstance());
            responseObserver.onCompleted();
        } catch (CredentialsValidationException e) {
            responseObserver.onError(
                    Status.UNAUTHENTICATED.withDescription("Invalid credentials")
                            .asRuntimeException()
            );
        } catch (Exception e) {
            log.error("Unexpected error during password verification [userId: '{}']", userId, e);
            responseObserver.onError(
                    Status.INTERNAL.withDescription("Internal error")
                            .asRuntimeException()
            );
        }
    }

}
