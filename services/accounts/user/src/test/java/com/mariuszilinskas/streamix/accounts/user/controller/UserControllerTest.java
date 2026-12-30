package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.*;
import com.mariuszilinskas.streamix.accounts.user.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.service.UserService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;
import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private JsonMapper objectMapper;

    private UUID userId;
    private UUID nonExistentId;
    private UpdateUserRequest updateUserRequest;
    private UpdateEmailRequest updateEmailRequest;
    private UserResponse userResponse;
    private UserResponse updatedUserResponse;
    private UpdateEmailResponse updateEmailResponse;

    @BeforeEach
    void setup() {
        objectMapper = new JsonMapper();
        userId = UUID.randomUUID();
        nonExistentId = UUID.randomUUID();

        updateUserRequest = new UpdateUserRequest("Johnny", "Doeson", "UK");
        updateEmailRequest = new UpdateEmailRequest("new@example.com", "Password123");

        userResponse = new UserResponse(userId, "John", "Doe", "john@example.com", "UK", "ACTIVE");
        updatedUserResponse = new UserResponse(userId, "Johnny", "Doeson", "john@example.com", "UK", "ACTIVE");
        updateEmailResponse = new UpdateEmailResponse(userId, "new@example.com", false);
    }

    @Test
    void testGetUser_Success() throws Exception {
        // Arrange
        when(userService.getUser(userId)).thenReturn(userResponse);

        // Act & Assert
        mockMvc.perform(get("/").header(USER_ID_HEADER, userId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void testGetUser_NotFound() throws Exception {
        // Arrange
        when(userService.getUser(nonExistentId)).thenThrow(
                new ResourceNotFoundException(User.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(get("/").header(USER_ID_HEADER, nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void testUpdateUser_Success() throws Exception {
        // Arrange
        when(userService.updateUser(userId, updateUserRequest)).thenReturn(updatedUserResponse);

        // Act & Assert
        mockMvc.perform(
                put("/").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateUserRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.firstName").value("Johnny"))
                .andExpect(jsonPath("$.lastName").value("Doeson"));
    }

    @Test
    void testUpdateUser_RequiredFieldsAreNull() throws Exception {
        // Arrange
        var invalidRequest = new UpdateUserRequest(null, null, null);

        // Act & Assert
        mockMvc.perform(
                put("/").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("firstName " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.lastName").value("lastName " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testUpdateUser_RequiredFieldsAreBlank() throws Exception {
        // Arrange
        var invalidRequest = new UpdateUserRequest(" ", " ", " ");

        // Act & Assert
        mockMvc.perform(
                put("/").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").value("firstName " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.lastName").value("lastName " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testUpdateUserEmail_Success() throws Exception {
        // Arrange
        when(userService.updateUserEmail(userId, updateEmailRequest)).thenReturn(updateEmailResponse);

        // Act & Assert
        mockMvc.perform(
                put("/email").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateEmailRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("new@example.com"));
    }

    @Test
    void testUpdateUserEmail_RequiredFieldsAreNull() throws Exception {
        // Arrange
        var invalidRequest = new UpdateEmailRequest(null, null);

        // Act & Assert
        mockMvc.perform(
                put("/email").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("email " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.password").value("password " + CANNOT_BE_BLANK));
    }

    @Test
    void testUpdateUserEmail_RequiredFieldsAreBlank() throws Exception {
        // Arrange
        var invalidRequest = new UpdateEmailRequest(" ", " ");

        // Act & Assert
        mockMvc.perform(
                put("/email").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("email " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.password").value("password " + CANNOT_BE_BLANK));
    }

    @Test
    void testUpdateUserEmail_InvalidEmail() throws Exception {
        // Arrange
        var invalidRequest = new UpdateEmailRequest("john.doe.email.com", "Password1!");

        // Act & Assert
        mockMvc.perform(
                put("/email").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value(INVALID_EMAIL));
    }

    @Test
    void testUpdateUserEmail_NotFound() throws Exception {
        // Arrange
        when(userService.updateUserEmail(nonExistentId, updateEmailRequest)).thenThrow(
                new ResourceNotFoundException(User.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(
                put("/email").header(USER_ID_HEADER, nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateEmailRequest))).andExpect(status().isNotFound());
    }

    @Test
    void acceptsAnAccountDeletionRequest() throws Exception {
        // Arrange
        var request = new AccountDeletionRequest("Password1!");

        // Act & Assert
        mockMvc.perform(
                delete("/").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));
        verify(userService).requestDeletion(userId, request);
    }

    @Test
    void rejectsAnAccountDeletionRequestWithAnIncorrectPassword() throws Exception {
        // Arrange
        var request = new AccountDeletionRequest("wrong-password");
        doThrow(new CredentialsValidationException()).when(userService).requestDeletion(userId, request);

        // Act & Assert
        mockMvc.perform(
                delete("/").header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAnAccountDeletionRequestWithoutAPassword() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/").header(USER_ID_HEADER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }

}
