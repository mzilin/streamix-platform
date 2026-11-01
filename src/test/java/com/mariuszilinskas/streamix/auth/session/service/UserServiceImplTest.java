package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.client.AccountFeignClient;
import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.model.UserRole;
import com.mariuszilinskas.streamix.auth.session.model.UserStatus;
import com.mariuszilinskas.streamix.auth.session.exception.FeignClientException;
import com.mariuszilinskas.streamix.auth.session.util.TestUtils;
import feign.FeignException;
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
    private AccountFeignClient accountFeignClient;

    @InjectMocks
    private UserServiceImpl userDetailsService;

    private final UUID userId = UUID.randomUUID();
    private final String email = "user@email.com";
    private AuthDetails authDetails;
    private final FeignException feignException = TestUtils.createFeignException();

    // ------------------------------------

    @BeforeEach
    void setUp() {
        authDetails = new AuthDetails(userId, List.of(UserRole.USER), List.of(), UserStatus.ACTIVE);
    }

    // ------------------------------------

    @Test
    void testGetUserAuthDetailsWithEmail_Success() {
        // Arrange
        when(accountFeignClient.getUserAuthDetailsByEmail(email)).thenReturn(authDetails);

        // Act
        userDetailsService.getUserAuthDetailsWithEmail(email);

        // Assert
        verify(accountFeignClient, times(1)).getUserAuthDetailsByEmail(email);
    }

    @Test
    void testGetUserAuthDetailsWithEmail_FeignException() {
        // Arrange
        doThrow(feignException).when(accountFeignClient).getUserAuthDetailsByEmail(email);

        // Act & Assert
        assertThrows(FeignClientException.class, () ->  userDetailsService.getUserAuthDetailsWithEmail(email));

        // Assert
        verify(accountFeignClient, times(1)).getUserAuthDetailsByEmail(email);
    }

    // ------------------------------------

    @Test
    void testGetUserAuthDetailsWithId_Success() {
        // Arrange
        when(accountFeignClient.getUserAuthDetailsByUserId(userId)).thenReturn(authDetails);

        // Act
        userDetailsService.getUserAuthDetailsWithId(userId);

        // Assert
        verify(accountFeignClient, times(1)).getUserAuthDetailsByUserId(userId);
    }

    @Test
    void testGetUserAuthDetailsWithId_FeignException() {
        // Arrange
        doThrow(feignException).when(accountFeignClient).getUserAuthDetailsByUserId(userId);

        // Act & Assert
        assertThrows(FeignClientException.class, () ->  userDetailsService.getUserAuthDetailsWithId(userId));

        // Assert
        verify(accountFeignClient, times(1)).getUserAuthDetailsByUserId(userId);
    }

    // ------------------------------------

}
