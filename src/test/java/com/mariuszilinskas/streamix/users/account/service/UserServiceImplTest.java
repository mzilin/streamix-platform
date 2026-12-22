package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.client.IdentityServiceGrpcClient;
import com.mariuszilinskas.streamix.users.account.dto.*;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.users.account.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.users.account.mapper.UserMapper;
import com.mariuszilinskas.streamix.users.account.model.UserStatus;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private IdentityServiceGrpcClient identityServiceGrpcClient;

    @Mock
    private FieldEncryptionService encryptionService;

    @Mock
    private DeterministicHashService deterministicHashService;

    private UserServiceImpl userService;

    private UUID userId;
    private String email;
    private String emailHash;
    private Instant createdAt;
    private InternalRegistrationRequest createUserRequest;
    private User user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "john@example.com";
        emailHash = "john-hash";
        createdAt = Instant.parse("2024-01-01T00:00:00Z");
        Instant updatedAt = Instant.parse("2024-06-01T00:00:00Z");

        createUserRequest = new InternalRegistrationRequest(
                UUID.randomUUID(),
                "John",
                "Doe",
                email,
                "United Kingdom"
        );

        user = new User(
                userId,
                UUID.randomUUID(),
                "enc:John",
                "enc:Doe",
                "enc:" + email,
                emailHash,
                "United Kingdom",
                createdAt
        );

        userService = new UserServiceImpl(
                userRepository,
                identityServiceGrpcClient,
                encryptionService,
                deterministicHashService,
                new UserMapper(encryptionService),
                Clock.fixed(updatedAt, ZoneOffset.UTC)
        );
    }

    @Test
    void testCreateUser_Success() {
        // Arrange
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        stubEncryption();
        stubDecryption();
        when(deterministicHashService.hash(createUserRequest.email())).thenReturn(emailHash);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        // Act
        UserResponse response = userService.createUser(createUserRequest);

        // Assert
        assertNotNull(response);

        verify(userRepository, times(1)).existsByEmailHash(emailHash);
        verify(userRepository, times(1)).saveAndFlush(captor.capture());

        User savedUser = captor.getValue();
        assertEquals(savedUser.getId(), response.id());
        assertEquals(createUserRequest.registrationId(), savedUser.getRegistrationId());
        assertEquals("enc:" + createUserRequest.firstName(), savedUser.getEncryptedFirstName());
        assertEquals("enc:" + createUserRequest.lastName(), savedUser.getEncryptedLastName());
        assertEquals("enc:" + createUserRequest.email(), savedUser.getEncryptedEmail());
        assertEquals(emailHash, savedUser.getEmailHash());
        assertEquals(createUserRequest.country(), savedUser.getCountry());
        assertEquals(UserStatus.PENDING, savedUser.getStatus());
        assertFalse(savedUser.isEmailVerified());
    }

    @Test
    void testCreateUser_EmailAlreadyExists() {
        // Arrange
        when(deterministicHashService.hash(createUserRequest.email())).thenReturn(emailHash);
        when(userRepository.existsByEmailHash(emailHash)).thenReturn(true);

        // Act & Assert
        assertThrows(RegistrationConflictException.class, () -> userService.createUser(createUserRequest));

        verify(userRepository, times(1)).existsByEmailHash(emailHash);
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void testGetUser_Success() {
        // Arrange
        user.verifyEmail(createdAt);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        stubDecryption();

        // Act
        UserResponse response = userService.getUser(userId);

        // Assert
        assertNotNull(response);
        assertEquals(user.getId(), response.id());
        assertEquals("John", response.firstName());
        assertEquals("Doe", response.lastName());
        assertEquals(email, response.email());
        assertEquals(user.getStatus().name(), response.status());

        verify(userRepository, times(1)).findById(userId);
    }

    @Test
    void testGetUser_NonExistentUser() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        when(userRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> userService.getUser(nonExistentId));

        verify(userRepository, times(1)).findById(nonExistentId);
    }

    @Test
    void testUpdateUser_Success() {
        // Arrange
        var request = new UpdateUserRequest("UpdatedFirstName", "UpdatedLastName", "UpdatedCountry");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        stubEncryption();
        stubDecryption();

        // Act
        UserResponse response = userService.updateUser(userId, request);

        // Assert
        assertNotNull(response);
        assertEquals(user.getId(), response.id());

        verify(userRepository, times(1)).findById(userId);

        assertEquals("enc:" + request.firstName(), user.getEncryptedFirstName());
        assertEquals("enc:" + request.lastName(), user.getEncryptedLastName());
        assertEquals(request.country(), user.getCountry());
    }

    @Test
    void testUpdateUser_NonExistentUser() {
        // Arrange
        var request = new UpdateUserRequest("UpdatedFirstName", "UpdatedLastName", "UpdatedCountry");

        UUID nonExistentId = UUID.randomUUID();
        when(userRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> userService.updateUser(nonExistentId, request));

        // Assert
        verify(userRepository, times(1)).findById(nonExistentId);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testUpdateUserEmail_Success() {
        // Arrange
        String password = "Password1!";
        String newEmail = "new_email@example.com";
        String newEmailHash = "new-email-hash";

        user.verifyEmail(createdAt);

        var emailRequest = new UpdateEmailRequest(newEmail, password);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn(newEmailHash);
        stubEncryption();
        stubDecryption();

        // Act
        UpdateEmailResponse response = userService.updateUserEmail(userId, emailRequest);

        // Assert
        assertNotNull(response);
        assertEquals(user.getId(), response.userId());
        assertEquals(newEmail, response.email());
        assertFalse(response.isEmailVerified());

        verify(userRepository, times(1)).findById(userId);
        verify(identityServiceGrpcClient, times(1)).verifyPassword(userId, password);
        verify(userRepository, times(1)).existsByEmailHash(newEmailHash);

        assertEquals("enc:" + newEmail, user.getEncryptedEmail());
        assertEquals(newEmailHash, user.getEmailHash());
    }

    @Test
    void testUpdateUserEmail_PasswordsDontMatch() {
        // Arrange
        String password = "wrongPassword";
        String newEmail = "new_email@example.com";

        var emailRequest = new UpdateEmailRequest(newEmail, password);

        doThrow(new PasswordValidationException())
                .when(identityServiceGrpcClient).verifyPassword(userId, password);

        // Act & Assert
        assertThrows(
                PasswordValidationException.class,
                () -> userService.updateUserEmail(userId, emailRequest)
        );

        // Assert
        verify(identityServiceGrpcClient, times(1)).verifyPassword(userId, password);
        verifyNoInteractions(userRepository);
        assertEquals("enc:" + email, user.getEncryptedEmail());
    }

    @Test
    void testUpdateUserEmail_NonExistentUser() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        String newEmail = "new_email@example.com";
        var emailRequest = new UpdateEmailRequest(newEmail, "Password1!");

        when(userRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.updateUserEmail(nonExistentId, emailRequest)
        );

        // Assert
        verify(identityServiceGrpcClient).verifyPassword(nonExistentId, emailRequest.password());
        verify(userRepository, times(1)).findById(nonExistentId);
        verify(userRepository, never()).existsByEmailHash(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testUpdateUserEmail_NewEmailAlreadyInUse() {
        // Arrange
        String password = "Password1!";
        String newEmail = "email_in_use@example.com";
        String newEmailHash = "new-email-hash";

        var emailRequest = new UpdateEmailRequest(newEmail, password);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn(newEmailHash);
        when(userRepository.existsByEmailHash(newEmailHash)).thenReturn(true);

        // Act & Assert
        assertThrows(
                RegistrationConflictException.class,
                () -> userService.updateUserEmail(userId, emailRequest)
        );

        // Assert
        verify(userRepository, times(1)).findById(userId);
        verify(identityServiceGrpcClient, times(1)).verifyPassword(userId, password);
        verify(userRepository, times(1)).existsByEmailHash(newEmailHash);
        assertEquals(emailHash, user.getEmailHash());
        assertEquals("enc:" + email, user.getEncryptedEmail());
    }

    @Test
    void testVerifyUserEmail_Success() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userService.verifyUser(userId);

        // Assert
        verify(userRepository, times(1)).findById(userId);

        assertTrue(user.isEmailVerified());
    }

    @Test
    void testVerifyUserEmail_NonExistentUser() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        when(userRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> userService.verifyUser(nonExistentId));

        // Assert
        verify(userRepository, times(1)).findById(nonExistentId);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void tesGetUserAuthDetailsWithEmail_Success() {
        // Arrange
        when(deterministicHashService.hash(email)).thenReturn(emailHash);
        when(userRepository.findByEmailHash(emailHash)).thenReturn(Optional.of(user));

        // Act
        AuthDetailsResponse response = userService.getUserAuthDetailsByEmail(email);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.userId());
        assertThat(user.getRoles()).containsExactlyInAnyOrderElementsOf(response.roles());
        assertThat(user.getAuthorities()).containsExactlyInAnyOrderElementsOf(response.authorities());

        verify(userRepository, times(1)).findByEmailHash(emailHash);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testGetUserAuthDetailsWithEmail_NonExistentUser() {
        // Arrange
        String nonExistentUserEmail = "some@email.com";
        String nonExistentEmailHash = "missing-email-hash";
        when(deterministicHashService.hash(nonExistentUserEmail)).thenReturn(nonExistentEmailHash);
        when(userRepository.findByEmailHash(nonExistentEmailHash)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserAuthDetailsByEmail(nonExistentUserEmail)
        );

        // Assert
        verify(userRepository, times(1)).findByEmailHash(nonExistentEmailHash);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void tesGetUserAuthDetailsWithId_Success() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        AuthDetailsResponse response = userService.getUserAuthDetailsByUserId(userId);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.userId());
        assertThat(user.getRoles()).containsExactlyInAnyOrderElementsOf(response.roles());
        assertThat(user.getAuthorities()).containsExactlyInAnyOrderElementsOf(response.authorities());

        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testGetUserAuthDetailsWithId_NonExistentUser() {
        // Arrange
        UUID nonExistentUserEId = UUID.randomUUID();
        when(userRepository.findById(nonExistentUserEId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserAuthDetailsByUserId(nonExistentUserEId)
        );

        // Assert
        verify(userRepository, times(1)).findById(nonExistentUserEId);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testDeleteUser_Success() {
        // Act & Assert
        userService.deleteUser(userId);
        verify(userRepository, times(1)).deleteById(userId);
    }

    private void stubEncryption() {
        when(encryptionService.encrypt(anyString()))
                .thenAnswer(invocation -> "enc:" + invocation.<String>getArgument(0));
    }

    private void stubDecryption() {
        when(encryptionService.decrypt(anyString()))
                .thenAnswer(invocation -> invocation.<String>getArgument(0).substring("enc:".length()));
    }

}
