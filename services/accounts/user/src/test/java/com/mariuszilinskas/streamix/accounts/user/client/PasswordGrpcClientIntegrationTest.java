package com.mariuszilinskas.streamix.accounts.user.client;

import com.google.protobuf.Empty;
import com.mariuszilinskas.streamix.accounts.user.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.contracts.grpc.auth.PasswordServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.auth.VerifyPasswordRequest;
import com.mariuszilinskas.streamix.web.exception.ServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.stream.Stream;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class PasswordGrpcClientIntegrationTest {

    private Server server;
    private ManagedChannel channel;
    private PasswordGrpcClient client;
    private UUID userId;
    private String password;
    private volatile Status downstreamStatus;
    private volatile VerifyPasswordRequest receivedRequest;

    @BeforeEach
    void setUp() throws IOException {
        userId = UUID.randomUUID();
        password = "test-only Password1!";
        downstreamStatus = Status.OK;
        var identity = new PasswordServiceGrpc.PasswordServiceImplBase() {

            @Override
            public void verifyPassword(VerifyPasswordRequest incoming, StreamObserver<Empty> observer) {
                receivedRequest = incoming;
                Status status = downstreamStatus;
                if (status.isOk()) {
                    observer.onNext(Empty.getDefaultInstance());
                    observer.onCompleted();
                } else {
                    observer.onError(status.asRuntimeException());
                }
            }

        };
        server = NettyServerBuilder.forAddress(new InetSocketAddress("127.0.0.1", 0))
                .addService(identity)
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort()).usePlaintext().build();
        client = new PasswordGrpcClient(PasswordServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5, SECONDS));
    }

    @AfterEach
    void disconnect() {
        if (channel != null) {
            channel.shutdownNow();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void sendsUserIdAndPasswordForVerification() {
        // Act & Assert
        assertDoesNotThrow(() -> client.verifyPassword(userId, password));
        assertNotNull(receivedRequest);
        assertEquals(userId.toString(), receivedRequest.getUserId());
        assertEquals(password, receivedRequest.getPassword());
    }

    @ParameterizedTest
    @MethodSource("passwordVerificationFailures")
    void translatesPasswordVerificationFailure(Status status, Class<? extends RuntimeException> expectedException) {
        // Arrange
        downstreamStatus = status;

        // Act & Assert
        assertThrowsExactly(expectedException, () -> client.verifyPassword(userId, password));
        assertNotNull(receivedRequest);
        assertEquals(userId.toString(), receivedRequest.getUserId());
    }

    private static Stream<Arguments> passwordVerificationFailures() {
        return Stream.of(
                arguments(Status.UNAUTHENTICATED, PasswordValidationException.class),
                arguments(Status.UNAVAILABLE, ServiceUnavailableException.class));
    }

}
