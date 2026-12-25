package com.mariuszilinskas.streamix.users.account.client;

import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.VerifyPasswordRequest;
import com.mariuszilinskas.streamix.users.account.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.web.exception.ServiceUnavailableException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordGrpcClient {

    private final PasswordServiceGrpc.PasswordServiceBlockingStub stub;

    public void verifyPassword(UUID userId, String password) {
        try {
            var request = VerifyPasswordRequest.newBuilder()
                    .setUserId(userId.toString())
                    .setPassword(password)
                    .build();
            stub.verifyPassword(request);
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.UNAUTHENTICATED) {
                throw new PasswordValidationException();
            }
            log.error("gRPC failure verifying password [userId: '{}'], status: {}",
                    userId, ex.getStatus().getCode());
            throw new ServiceUnavailableException("Identity", ex);
        }
    }
}
