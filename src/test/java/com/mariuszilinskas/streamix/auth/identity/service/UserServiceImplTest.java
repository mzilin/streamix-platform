package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.UserGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.auth.identity.model.UserRole;
import com.mariuszilinskas.streamix.auth.identity.model.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    @Mock
    private UserGrpcClient userGrpcClient;

    @InjectMocks
    private UserServiceImpl userService;

    private final UUID userId = UUID.randomUUID();
    private final String email = "user@email.com";
    private AuthDetails authDetails;

    // ------------------------------------

    @BeforeEach
    void setUp() {
        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.ACTIVE);
    }

    // ------------------------------------

    @Test
    void testGetUserAuthDetailsWithEmail_Success() {
        // Arrange
        when(userGrpcClient.getAuthDetailsByEmail(email)).thenReturn(authDetails);

        // Act
        userService.getUserAuthDetailsWithEmail(email);

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByEmail(email);
    }

    @Test
    void testGetUserAuthDetailsWithEmail_NotFound() {
        // Arrange
        doThrow(CredentialsValidationException.class).when(userGrpcClient).getAuthDetailsByEmail(email);

        // Act & Assert
        assertThrows(CredentialsValidationException.class, () -> userService.getUserAuthDetailsWithEmail(email));

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByEmail(email);
    }

    // ------------------------------------

}
