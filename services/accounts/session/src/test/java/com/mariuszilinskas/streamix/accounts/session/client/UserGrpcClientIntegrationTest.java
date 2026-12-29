package com.mariuszilinskas.streamix.accounts.session.client;

import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.accounts.session.exception.UserRetrievalException;
import com.mariuszilinskas.streamix.accounts.session.model.UserAuthority;
import com.mariuszilinskas.streamix.accounts.session.model.UserRole;
import com.mariuszilinskas.streamix.accounts.session.model.UserStatus;
import com.mariuszilinskas.streamix.contracts.grpc.user.AuthDetailsResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByEmailRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByUserIdRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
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
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static com.mariuszilinskas.streamix.contracts.grpc.user.UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS;
import static com.mariuszilinskas.streamix.contracts.grpc.user.UserRole.USER_ROLE_ADMIN;
import static com.mariuszilinskas.streamix.contracts.grpc.user.UserRole.USER_ROLE_USER;
import static com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus.USER_STATUS_ACTIVE;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class UserGrpcClientIntegrationTest {

    private Server server;
    private ManagedChannel channel;
    private UserGrpcClient client;
    private AuthDetails expectedDetails;
    private String email;
    private volatile Status downstreamStatus;
    private volatile String receivedEmail;
    private volatile String receivedUserId;

    @BeforeEach
    void setUp() throws IOException {
        UUID userId = UUID.randomUUID();
        email = "alex@example.org";
        expectedDetails = new AuthDetails(
                userId,
                List.of(UserRole.USER, UserRole.ADMIN),
                List.of(UserAuthority.MANAGE_SETTINGS),
                UserStatus.ACTIVE);
        downstreamStatus = Status.OK;
        var reply = AuthDetailsResponse.newBuilder()
                .setUserId(userId.toString())
                .addRoles(USER_ROLE_USER)
                .addRoles(USER_ROLE_ADMIN)
                .addAuthorities(USER_AUTHORITY_MANAGE_SETTINGS)
                .setStatus(USER_STATUS_ACTIVE)
                .build();
        var account = new UserServiceGrpc.UserServiceImplBase() {

            @Override
            public void getAuthDetailsByEmail(
                    GetAuthDetailsByEmailRequest incoming,
                    StreamObserver<AuthDetailsResponse> observer
            ) {
                receivedEmail = incoming.getEmail();
                respond(observer, reply);
            }

            @Override
            public void getAuthDetailsByUserId(
                    GetAuthDetailsByUserIdRequest incoming,
                    StreamObserver<AuthDetailsResponse> observer
            ) {
                receivedUserId = incoming.getUserId();
                respond(observer, reply);
            }

        };
        server = NettyServerBuilder.forAddress(new InetSocketAddress("127.0.0.1", 0))
                .addService(account)
                .build()
                .start();
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort()).usePlaintext().build();
        client = new UserGrpcClient(UserServiceGrpc.newBlockingStub(channel).withDeadlineAfter(5, SECONDS));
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
    void looksUpAuthDetailsByEmail() {
        // Act
        var response = client.getAuthDetailsByEmail(email);

        // Assert
        assertEquals(email, receivedEmail);
        assertEquals(expectedDetails, response);
    }

    @Test
    void looksUpAuthDetailsByUserId() {
        // Act
        var response = client.getAuthDetailsByUserId(expectedDetails.userId());

        // Assert
        assertEquals(expectedDetails.userId().toString(), receivedUserId);
        assertEquals(expectedDetails, response);
    }

    @ParameterizedTest
    @MethodSource("lookupFailures")
    void translatesAuthDetailsLookupFailure(Status status, Class<? extends RuntimeException> expectedException) {
        // Arrange
        downstreamStatus = status;

        // Act & Assert
        assertThrowsExactly(expectedException, () -> client.getAuthDetailsByEmail(email));
        assertThrowsExactly(expectedException, () -> client.getAuthDetailsByUserId(expectedDetails.userId()));
        assertEquals(email, receivedEmail);
        assertEquals(expectedDetails.userId().toString(), receivedUserId);
    }

    private static Stream<Arguments> lookupFailures() {
        return Stream.of(
                arguments(Status.NOT_FOUND, ResourceNotFoundException.class),
                arguments(Status.UNAVAILABLE, UserRetrievalException.class));
    }

    private void respond(StreamObserver<AuthDetailsResponse> observer, AuthDetailsResponse reply) {
        Status status = downstreamStatus;
        if (status.isOk()) {
            observer.onNext(reply);
            observer.onCompleted();
        } else {
            observer.onError(status.asRuntimeException());
        }
    }

}
