package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.exception.AccountServiceUnavailableException;
import com.mariuszilinskas.streamix.auth.identity.exception.DuplicateRegistrationException;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegisterUserResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.RegistrationServiceGrpc;
import com.mariuszilinskas.streamix.web.exception.DownstreamServiceException;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class RegistrationGrpcClientIntegrationTest {

    private Server server;
    private ManagedChannel channel;
    private RegistrationGrpcClient client;
    private AccountRegistrationRequest request;
    private AccountRegistrationResponse expectedResponse;
    private volatile Status downstreamStatus;
    private volatile RegisterUserRequest receivedRequest;

    @BeforeEach
    void setUp() throws IOException {
        request = new AccountRegistrationRequest(UUID.randomUUID(), "ALEX", "Smith", "ALEX@example.org", "GB");
        expectedResponse = new AccountRegistrationResponse(UUID.randomUUID(), "alex@example.org", "Alex");
        downstreamStatus = Status.OK;
        var reply = RegisterUserResponse.newBuilder()
                .setUserId(expectedResponse.userId().toString())
                .setEmail(expectedResponse.email())
                .setFirstName(expectedResponse.firstName())
                .build();
        var account = new RegistrationServiceGrpc.RegistrationServiceImplBase() {

            @Override
            public void registerUser(RegisterUserRequest incoming, StreamObserver<RegisterUserResponse> observer) {
                receivedRequest = incoming;
                Status status = downstreamStatus;
                if (status.isOk()) {
                    observer.onNext(reply);
                    observer.onCompleted();
                } else {
                    observer.onError(status.asRuntimeException());
                }
            }

        };
        server = NettyServerBuilder.forAddress(new InetSocketAddress("127.0.0.1", 0))
                .addService(account)
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort()).usePlaintext().build();
        var stub = RegistrationServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5, SECONDS);
        client = new RegistrationGrpcClient(stub);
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
    void mapsRegistrationRequestAndResponse() {
        // Arrange
        var expectedRequest = RegisterUserRequest.newBuilder()
                .setRegistrationId(request.registrationId().toString())
                .setFirstName(request.firstName())
                .setLastName(request.lastName())
                .setEmail(request.email())
                .setCountry(request.country())
                .build();

        // Act
        var response = client.registerUser(request);

        // Assert
        assertEquals(expectedRequest, receivedRequest);
        assertEquals(expectedResponse, response);
    }

    @ParameterizedTest
    @MethodSource("registrationFailures")
    void translatesRegistrationFailure(Status status, Class<? extends RuntimeException> expectedException) {
        // Arrange
        downstreamStatus = status;

        // Act & Assert
        assertThrowsExactly(expectedException, () -> client.registerUser(request));
        assertNotNull(receivedRequest);
        assertEquals(request.registrationId().toString(), receivedRequest.getRegistrationId());
    }

    private static Stream<Arguments> registrationFailures() {
        return Stream.of(
                arguments(Status.ALREADY_EXISTS, DuplicateRegistrationException.class),
                arguments(Status.UNAUTHENTICATED, DownstreamServiceException.class),
                arguments(Status.PERMISSION_DENIED, DownstreamServiceException.class),
                arguments(Status.UNAVAILABLE, AccountServiceUnavailableException.class));
    }

}
