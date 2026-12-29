package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.client.UserGrpcClient;
import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.accounts.session.exception.UserRetrievalException;
import com.mariuszilinskas.streamix.accounts.session.model.UserRole;
import com.mariuszilinskas.streamix.accounts.session.model.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    @Mock
    private UserGrpcClient userGrpcClient;

    @InjectMocks
    private UserServiceImpl userDetailsService;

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
        userDetailsService.getUserAuthDetailsWithEmail(email);

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByEmail(email);
    }

    @Test
    void testGetUserAuthDetailsWithEmail_GrpcException() {
        // Arrange
        doThrow(new UserRetrievalException()).when(userGrpcClient).getAuthDetailsByEmail(email);

        // Act & Assert
        assertThrows(UserRetrievalException.class, () -> userDetailsService.getUserAuthDetailsWithEmail(email));

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByEmail(email);
    }

    // ------------------------------------

    @Test
    void testGetUserAuthDetailsWithId_Success() {
        // Arrange
        when(userGrpcClient.getAuthDetailsByUserId(userId)).thenReturn(authDetails);

        // Act
        userDetailsService.getUserAuthDetailsWithId(userId);

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByUserId(userId);
    }

    @Test
    void testGetUserAuthDetailsWithId_GrpcException() {
        // Arrange
        doThrow(new UserRetrievalException()).when(userGrpcClient).getAuthDetailsByUserId(userId);

        // Act & Assert
        assertThrows(UserRetrievalException.class, () -> userDetailsService.getUserAuthDetailsWithId(userId));

        // Assert
        verify(userGrpcClient, times(1)).getAuthDetailsByUserId(userId);
    }

    // ------------------------------------

}
