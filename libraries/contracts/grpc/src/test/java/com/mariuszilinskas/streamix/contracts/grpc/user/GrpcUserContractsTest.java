package com.mariuszilinskas.streamix.contracts.grpc.user;

import com.google.protobuf.Descriptors.FieldDescriptor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrpcUserContractsTest {

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForGetAuthDetailsByUserIdRequest() {
        // Act
        List<String> fields = GetAuthDetailsByUserIdRequest.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("user_id"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetAuthDetailsByUserIdRequest() throws Exception {
        // Arrange
        GetAuthDetailsByUserIdRequest request = GetAuthDetailsByUserIdRequest.newBuilder()
                .setUserId("user-uuid-123")
                .build();

        // Act
        GetAuthDetailsByUserIdRequest result = GetAuthDetailsByUserIdRequest.parseFrom(request.toByteArray());

        // Assert
        assertEquals(request.getUserId(), result.getUserId());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForAuthDetailsResponse() {
        // Act
        List<String> fields = AuthDetailsResponse.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("user_id", "roles", "authorities", "status"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeAuthDetailsResponse() throws Exception {
        // Arrange
        AuthDetailsResponse response = AuthDetailsResponse.newBuilder()
                .setUserId("user-uuid-123")
                .addRoles(UserRole.USER_ROLE_USER)
                .addAuthorities(UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS)
                .setStatus(UserStatus.USER_STATUS_ACTIVE)
                .build();

        // Act
        AuthDetailsResponse result = AuthDetailsResponse.parseFrom(response.toByteArray());

        // Assert
        assertEquals(response.getUserId(), result.getUserId());
        assertEquals(response.getRolesList(), result.getRolesList());
        assertEquals(response.getAuthoritiesList(), result.getAuthoritiesList());
        assertEquals(response.getStatus(), result.getStatus());
    }

}
