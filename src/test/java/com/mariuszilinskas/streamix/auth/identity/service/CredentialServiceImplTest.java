package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.SetupCredentialsRequest;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CredentialServiceImplTest {

    @Mock
    private PasswordService passwordService;

    @Mock
    private PasscodeService passcodeService;

    @InjectMocks
    private CredentialServiceImpl credentialService;

    private final UUID userId = UUID.randomUUID();
    private final String firstName = "firstName";
    private final String email = "user@email.com";
    private final String password = "Password1!";

    // ------------------------------------

    @Test
    void testSetupCredentials_Success() {
        // Arrange
        SetupCredentialsRequest request = new SetupCredentialsRequest(userId, firstName, email, password);

        doNothing().when(passwordService).setupPassword(userId, password);
        doNothing().when(passcodeService).createPasscode(userId, firstName, email);

        // Act
        credentialService.setupCredentials(request);

        // Assert
        verify(passwordService, times(1)).setupPassword(userId, password);
        verify(passcodeService, times(1)).createPasscode(userId, firstName, email);
    }

    @Test
    void testSetupCredentials_PasswordSetupFails() {
        // Arrange
        SetupCredentialsRequest request = new SetupCredentialsRequest(userId, firstName, email, password);

        doThrow(ResourceNotFoundException.class).when(passwordService).setupPassword(userId, password);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> credentialService.setupCredentials(request));

        // Assert
        verify(passwordService, times(1)).setupPassword(userId, password);
        verify(passcodeService, never()).createPasscode(any(UUID.class), anyString(), anyString());
    }

    @Test
    void testSetupCredentials_PasscodeCreationFails() {
        // Arrange
        SetupCredentialsRequest request = new SetupCredentialsRequest(userId, firstName, email, password);

        doNothing().when(passwordService).setupPassword(userId, password);
        doThrow(ResourceNotFoundException.class).when(passcodeService).createPasscode(userId, firstName, email);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> credentialService.setupCredentials(request));

        // Assert
        verify(passwordService, times(1)).setupPassword(userId, password);
        verify(passcodeService, times(1)).createPasscode(userId, firstName, email);
    }

    // ------------------------------------
}