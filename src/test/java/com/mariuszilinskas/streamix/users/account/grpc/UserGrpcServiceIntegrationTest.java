package com.mariuszilinskas.streamix.users.account.grpc;

import com.mariuszilinskas.streamix.contracts.grpc.user.*;
import org.junit.jupiter.api.Test;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UserGrpcServiceIntegrationTest extends AccountGrpcTestSupport {

    @Test
    void sessionCanReadRegisteredUsers() {
        // Arrange
        var userId = identityRegistration.withDeadlineAfter(5, SECONDS)
                .registerUser(request).getUserId();
        var users = UserServiceGrpc.newBlockingStub(sessionChannel);
        var authById = GetAuthDetailsByUserIdRequest.newBuilder().setUserId(userId).build();
        var authByEmail = GetAuthDetailsByEmailRequest.newBuilder()
                .setEmail(request.getEmail()).build();
        var userRequest = GetUserRequest.newBuilder().setUserId(userId).build();

        // Act
        var byId = users.withDeadlineAfter(5, SECONDS).getAuthDetailsByUserId(authById);
        var byEmail = users.withDeadlineAfter(5, SECONDS).getAuthDetailsByEmail(authByEmail);
        var user = users.withDeadlineAfter(5, SECONDS).getUser(userRequest);

        // Assert
        assertEquals(UserStatus.USER_STATUS_PENDING, byId.getStatus());
        assertEquals(byId, byEmail);
        assertEquals(request.getEmail(), user.getEmail());
    }
}
