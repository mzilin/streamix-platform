package com.mariuszilinskas.streamix.users.account.controller;

import com.mariuszilinskas.streamix.security.config.StreamixApiKeyAutoConfiguration;
import com.mariuszilinskas.streamix.security.config.StreamixSecurityAutoConfiguration;
import com.mariuszilinskas.streamix.users.account.controller.admin.UserAdminController;
import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserAdminController.class)
@ImportAutoConfiguration({
        StreamixApiKeyAutoConfiguration.class,
        StreamixSecurityAutoConfiguration.class,
        ServletWebSecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class
})
public class UserAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserAdminService userAdminService;

    @Value("${streamix.security.inbound-keys.infra-gateway}")
    private String gatewayApiKey;

    private UUID userId;
    private UUID nonExistentId;
    private UserAdminResponse userAdminResponse;
    private HttpHeaders headers;

    @BeforeEach
    void setup() {
        userId = UUID.randomUUID();
        nonExistentId = UUID.randomUUID();

        headers = new HttpHeaders();
        headers.set(SERVICE_NAME_HEADER, "infra-gateway");
        headers.set(API_KEY_HEADER, gatewayApiKey);
        headers.set(USER_ID_HEADER, userId.toString());
        headers.set(USER_ROLE_HEADER, UserRole.ADMIN.name());
        userAdminResponse = new UserAdminResponse(
                userId,
                "John",
                "Doe",
                "john@example.com",
                "UK",
                true,
                "ACTIVE",
                Set.of(UserRole.USER),
                Set.of(),
                null
        );
    }

    @Test
    void testGetUsers_Success() throws Exception {
        // Arrange
        when(userAdminService.getUsers()).thenReturn(List.of(userAdminResponse));

        // Act & Assert
        mockMvc.perform(get("/admin/users").headers(headers))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(userId.toString()))
                .andExpect(jsonPath("$[0].email").value("john@example.com"));
    }

    @Test
    void testGetUsers_NonAdminForbidden() throws Exception {
        // Arrange
        headers.set(USER_ROLE_HEADER, UserRole.USER.name());

        // Act & Assert
        mockMvc.perform(get("/admin/users").headers(headers))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void testGrantUserRole_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/admin/users/{userId}/role/{userRole}", userId, UserRole.ADMIN)
                        .headers(headers))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userAdminService).grantUserRole(userId, UserRole.ADMIN);
    }

    @Test
    void testGrantUserRole_NotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(User.class, "id", nonExistentId))
                .when(userAdminService).grantUserRole(nonExistentId, UserRole.ADMIN);

        // Act & Assert
        mockMvc.perform(post("/admin/users/{userId}/role/{userRole}", nonExistentId, UserRole.ADMIN)
                        .headers(headers))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void testRemoveUserRole_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/admin/users/{userId}/role/{userRole}", userId, UserRole.USER)
                        .headers(headers))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userAdminService).removeUserRole(userId, UserRole.USER);
    }

    @Test
    void testRemoveUserRole_NotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(User.class, "id", nonExistentId))
                .when(userAdminService).removeUserRole(nonExistentId, UserRole.ADMIN);

        // Act & Assert
        mockMvc.perform(delete("/admin/users/{userId}/role/{userRole}", nonExistentId, UserRole.ADMIN)
                        .headers(headers))
                .andExpect(status().isNotFound());
    }

    @Test
    void testSuspendUser_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(patch("/admin/users/{userId}/suspend", userId)
                        .headers(headers))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userAdminService).suspendUser(userId);
    }

    @Test
    void testSuspendUser_NotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(User.class, "id", nonExistentId))
                .when(userAdminService).suspendUser(nonExistentId);

        // Act & Assert
        mockMvc.perform(patch("/admin/users/{userId}/suspend", nonExistentId)
                        .headers(headers))
                .andExpect(status().isNotFound());
    }

}
