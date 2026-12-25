package com.mariuszilinskas.streamix.users.account.grpc;

import com.mariuszilinskas.streamix.contracts.grpc.user.*;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.Executors;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationGrpcServiceIntegrationTest extends AccountGrpcTestSupport {

    @Test
    void registrationRequiresAnApiKey() {
        // Arrange
        var anonymous = RegistrationServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(5, SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> anonymous.registerUser(request)
        );
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
    }

    @Test
    void registrationRejectsApiKeyForAnotherCaller() {
        // Arrange
        var wrongKey = RegistrationServiceGrpc
                .newBlockingStub(caller(AUTH_IDENTITY, sessionApiKey))
                .withDeadlineAfter(5, SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> wrongKey.registerUser(request)
        );
        assertEquals(Status.Code.UNAUTHENTICATED, error.getStatus().getCode());
    }

    @Test
    void sessionCannotRegisterUsers() {
        // Arrange
        var registration = RegistrationServiceGrpc.newBlockingStub(sessionChannel)
                .withDeadlineAfter(5, SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> registration.registerUser(request)
        );
        assertEquals(Status.Code.PERMISSION_DENIED, error.getStatus().getCode());
    }

    @Test
    void registrationRejectsAnInvalidEmail() {
        // Arrange
        var invalid = request.toBuilder().setEmail("bad-email").build();
        var registration = identityRegistration.withDeadlineAfter(5, SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> registration.registerUser(invalid)
        );
        assertEquals(Status.Code.INVALID_ARGUMENT, error.getStatus().getCode());
    }

    @Test
    void registrationIsIdempotentForConcurrentAndRepeatedRequests() throws Exception {
        // Arrange
        var registration = identityRegistration.withDeadlineAfter(5, SECONDS);

        // Act
        RegisterUserResponse result;
        RegisterUserResponse concurrentResult;
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var concurrent = pool.submit(() -> registration.registerUser(request));
            result = registration.registerUser(request);
            concurrentResult = concurrent.get(5, SECONDS);
        }
        var replay = identityRegistration.withDeadlineAfter(5, SECONDS).registerUser(request);

        // Assert
        assertEquals(result, concurrentResult);
        assertEquals(result, replay);
        verify(outbox).save(eq(UUID.fromString(result.getUserId())), any(), any(), any());
    }

    @Test
    void registrationRejectsAChangedEmailForTheSameRegistrationId() {
        // Arrange
        identityRegistration.withDeadlineAfter(5, SECONDS).registerUser(request);
        var changed = request.toBuilder().setEmail("other@example.org").build();
        var registration = identityRegistration.withDeadlineAfter(5, SECONDS);

        // Act & Assert
        var error = assertThrows(
                StatusRuntimeException.class,
                () -> registration.registerUser(changed)
        );
        assertEquals(Status.Code.ALREADY_EXISTS, error.getStatus().getCode());
    }
}
