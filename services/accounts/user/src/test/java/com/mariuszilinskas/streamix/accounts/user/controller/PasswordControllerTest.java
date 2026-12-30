package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.accounts.user.service.PasswordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PasswordController.class)
class PasswordControllerTest {

    private static final String UPDATE_BODY = """
            {"currentPassword":"Password1!","newPassword":"NewPassword2!"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordService passwordService;

    @Test
    void acceptsARecoveryRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(put("/passwords/recovery-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":" USER@EXAMPLE.COM "}
                        """))
                .andExpect(status().isNoContent());
        verify(passwordService).requestPasswordRecovery(new PasswordRecoveryRequest("user@example.com"));
    }

    @Test
    void acceptsAResetRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(put("/passwords/resets")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"password":"NewPassword2!","resetToken":"token"}
                        """))
                .andExpect(status().isNoContent());
        verify(passwordService).resetPassword(new PasswordResetRequest("NewPassword2!", "token"));
    }

    @Test
    void changesThePasswordForTheUserInTheTrustedHeader() throws Exception {
        // Arrange
        UUID userId = UUID.randomUUID();

        // Act & Assert
        mockMvc.perform(put("/passwords")
                .header(USER_ID_HEADER, userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(UPDATE_BODY))
                .andExpect(status().isNoContent());
        verify(passwordService).updatePassword(userId, new PasswordUpdateRequest("Password1!", "NewPassword2!"));
    }

    @Test
    void rejectsPasswordChangesWithoutTheTrustedUserHeader() throws Exception {
        // Act & Assert
        mockMvc.perform(put("/passwords")
                .contentType(MediaType.APPLICATION_JSON)
                .content(UPDATE_BODY))
                .andExpect(result -> assertInstanceOf(
                        MissingRequestHeaderException.class,
                        result.getResolvedException()));
        verifyNoInteractions(passwordService);
    }

}
