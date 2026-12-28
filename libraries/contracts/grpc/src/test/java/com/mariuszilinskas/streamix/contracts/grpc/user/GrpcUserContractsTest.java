package com.mariuszilinskas.streamix.contracts.grpc.user;

import com.google.protobuf.Descriptors.FieldDescriptor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrpcUserContractsTest {

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForGetAuthDetailsByEmailRequest() {
        // Act
        List<String> fields = GetAuthDetailsByEmailRequest.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("email"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetAuthDetailsByEmailRequest() throws Exception {
        // Arrange
        GetAuthDetailsByEmailRequest request = GetAuthDetailsByEmailRequest.newBuilder()
                .setEmail("john.doe@example.com")
                .build();

        // Act
        GetAuthDetailsByEmailRequest result = GetAuthDetailsByEmailRequest.parseFrom(request.toByteArray());

        // Assert
        assertEquals(request.getEmail(), result.getEmail());
    }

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
    void shouldHaveCorrectFieldsForGetUserRequest() {
        // Act
        List<String> fields = GetUserRequest.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("user_id"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetUserRequest() throws Exception {
        // Arrange
        GetUserRequest request = GetUserRequest.newBuilder().setUserId("user-uuid-123").build();

        // Act
        GetUserRequest result = GetUserRequest.parseFrom(request.toByteArray());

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

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForUserResponse() {
        // Act
        List<String> fields = UserResponse.getDescriptor().getFields().stream().map(FieldDescriptor::getName).toList();

        // Assert
        assertEquals(List.of("first_name", "last_name", "email"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserResponse() throws Exception {
        // Arrange
        UserResponse response = UserResponse.newBuilder()
                .setFirstName("John")
                .setLastName("Doe")
                .setEmail("john.doe@example.com")
                .build();

        // Act
        UserResponse result = UserResponse.parseFrom(response.toByteArray());

        // Assert
        assertEquals(response.getFirstName(), result.getFirstName());
        assertEquals(response.getLastName(), result.getLastName());
        assertEquals(response.getEmail(), result.getEmail());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForRegisterUserRequest() {
        // Act
        List<String> fields = RegisterUserRequest.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("registration_id", "first_name", "last_name", "email", "country"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeRegisterUserRequest() throws Exception {
        // Arrange
        RegisterUserRequest request = RegisterUserRequest.newBuilder()
                .setRegistrationId("reg-id-123")
                .setFirstName("John")
                .setLastName("Doe")
                .setEmail("john.doe@example.com")
                .setCountry("US")
                .build();

        // Act
        RegisterUserRequest result = RegisterUserRequest.parseFrom(request.toByteArray());

        // Assert
        assertEquals(request.getRegistrationId(), result.getRegistrationId());
        assertEquals(request.getFirstName(), result.getFirstName());
        assertEquals(request.getLastName(), result.getLastName());
        assertEquals(request.getEmail(), result.getEmail());
        assertEquals(request.getCountry(), result.getCountry());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForRegisterUserResponse() {
        // Act
        List<String> fields = RegisterUserResponse.getDescriptor()
                .getFields()
                .stream()
                .map(FieldDescriptor::getName)
                .toList();

        // Assert
        assertEquals(List.of("user_id", "email", "first_name"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeRegisterUserResponse() throws Exception {
        // Arrange
        RegisterUserResponse response = RegisterUserResponse.newBuilder()
                .setUserId("user-uuid-123")
                .setEmail("john.doe@example.com")
                .setFirstName("John")
                .build();

        // Act
        RegisterUserResponse result = RegisterUserResponse.parseFrom(response.toByteArray());

        // Assert
        assertEquals(response.getUserId(), result.getUserId());
        assertEquals(response.getEmail(), result.getEmail());
        assertEquals(response.getFirstName(), result.getFirstName());
    }

}
