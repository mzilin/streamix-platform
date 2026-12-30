package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.*;
import com.mariuszilinskas.streamix.accounts.user.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.PasswordValidationException;
import com.mariuszilinskas.streamix.accounts.user.exception.RegistrationConflictException;
import com.mariuszilinskas.streamix.accounts.user.mapper.UserMapper;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.accounts.user.model.UserStatus;
import com.mariuszilinskas.streamix.accounts.user.properties.KafkaProperties;
import com.mariuszilinskas.streamix.accounts.user.repository.UserRepository;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeleted;
import com.mariuszilinskas.streamix.contracts.kafka.user.UserDeletionRequested;
import com.mariuszilinskas.streamix.cryptography.service.DeterministicHashService;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    private static final String DELETION_REQUESTED_TOPIC = "streamix.user.deletion.requested";
    private static final String USER_DELETED_TOPIC = "streamix.user.deleted";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordService passwordService;

    @Mock
    private VerificationEmailService verificationEmailService;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private TransactionStatus transactionStatus;

    @Mock
    private AccountOutboxService outboxService;

    @Mock
    private FieldEncryptionService encryptionService;

    @Mock
    private DeterministicHashService deterministicHashService;

    private UserServiceImpl userService;

    private UUID userId;
    private String email;
    private String emailHash;
    private Instant createdAt;
    private Instant updatedAt;
    private InternalRegistrationRequest createUserRequest;
    private User user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "john@example.com";
        emailHash = "john-hash";
        createdAt = Instant.parse("2024-01-01T00:00:00Z");
        updatedAt = Instant.parse("2024-06-01T00:00:00Z");
        var kafkaProperties = new KafkaProperties(
            new KafkaProperties.Topics("streamix.user.registered", DELETION_REQUESTED_TOPIC, USER_DELETED_TOPIC),
            null);

        createUserRequest = new InternalRegistrationRequest(UUID.randomUUID(), "John", "Doe", email, "United Kingdom");

        user = new User(
            userId,
            UUID.randomUUID(),
            "enc:John",
            "enc:Doe",
            "enc:" + email,
            emailHash,
            "United Kingdom",
            createdAt);

        userService = new UserServiceImpl(
            userRepository,
            passwordService,
            encryptionService,
            deterministicHashService,
            new UserMapper(encryptionService),
            Clock.fixed(updatedAt, ZoneOffset.UTC),
            verificationEmailService,
            new TransactionTemplate(transactionManager),
            outboxService,
            kafkaProperties);
    }

    @Test
    void testCreateUser_Success() {
        // Arrange
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        stubEncryption();
        stubDecryption();
        when(deterministicHashService.hash(createUserRequest.email())).thenReturn(emailHash);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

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
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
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
        var order = inOrder(passwordService, transactionManager, verificationEmailService);
        order.verify(passwordService).verifyPassword(new PasswordVerificationRequest(userId, password));
        order.verify(transactionManager).getTransaction(any());
        order.verify(verificationEmailService).enqueue(userId, "enc:John", "enc:" + newEmail);
        order.verify(transactionManager).commit(transactionStatus);
        verify(userRepository, times(1)).existsByEmailHash(newEmailHash);

        assertEquals("enc:" + newEmail, user.getEncryptedEmail());
        assertEquals(newEmailHash, user.getEmailHash());
        assertEquals(UserStatus.PENDING, user.getStatus());
    }

    @Test
    void testUpdateUserEmail_PasswordsDontMatch() {
        // Arrange
        String password = "wrongPassword";
        String newEmail = "new_email@example.com";

        var emailRequest = new UpdateEmailRequest(newEmail, password);

        var verification = new PasswordVerificationRequest(userId, password);
        doThrow(new CredentialsValidationException()).when(passwordService).verifyPassword(verification);

        // Act & Assert
        assertThrows(PasswordValidationException.class, () -> userService.updateUserEmail(userId, emailRequest));

        // Assert
        verify(passwordService).verifyPassword(verification);
        verifyNoInteractions(userRepository, transactionManager, verificationEmailService);
        assertEquals("enc:" + email, user.getEncryptedEmail());
    }

    @Test
    void testUpdateUserEmail_NonExistentUser() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        String newEmail = "new_email@example.com";
        var emailRequest = new UpdateEmailRequest(newEmail, "Password1!");

        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(deterministicHashService.hash(newEmail)).thenReturn("new-email-hash");
        when(userRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> userService.updateUserEmail(nonExistentId, emailRequest));

        // Assert
        verify(passwordService).verifyPassword(new PasswordVerificationRequest(nonExistentId, emailRequest.password()));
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

        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn(newEmailHash);
        when(userRepository.existsByEmailHash(newEmailHash)).thenReturn(true);

        // Act & Assert
        assertThrows(RegistrationConflictException.class, () -> userService.updateUserEmail(userId, emailRequest));

        // Assert
        verify(userRepository, times(1)).findById(userId);
        verify(passwordService).verifyPassword(new PasswordVerificationRequest(userId, password));
        verify(userRepository, times(1)).existsByEmailHash(newEmailHash);
        verifyNoInteractions(verificationEmailService);
        assertEquals(emailHash, user.getEmailHash());
        assertEquals("enc:" + email, user.getEncryptedEmail());
    }

    @Test
    void keepsVerificationWhenTheAddressIsUnchanged() {
        // Arrange
        user.verifyEmail(createdAt);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(email)).thenReturn(emailHash);
        stubDecryption();

        // Act
        var response = userService.updateUserEmail(userId, new UpdateEmailRequest(email, "Password1!"));

        // Assert
        assertTrue(response.isEmailVerified());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
        verifyNoInteractions(verificationEmailService);
        verify(userRepository, never()).existsByEmailHash(anyString());
    }

    @Test
    void mapsAConcurrentClaimToTheDuplicateEmailResponseAfterRollback() {
        // Arrange
        String newEmail = "new@example.com";
        String newEmailHash = "new-email-hash";
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn(newEmailHash);
        when(userRepository.existsByEmailHash(newEmailHash)).thenReturn(false, true);
        stubEncryption();
        stubDecryption();
        doThrow(new DataIntegrityViolationException("Duplicate email")).when(verificationEmailService)
                .enqueue(userId, "enc:John", "enc:" + newEmail);

        // Act & Assert
        var request = new UpdateEmailRequest(newEmail, "Password1!");
        assertThrows(RegistrationConflictException.class, () -> userService.updateUserEmail(userId, request));
        var order = inOrder(verificationEmailService, transactionManager, userRepository);
        order.verify(verificationEmailService).enqueue(userId, "enc:John", "enc:" + newEmail);
        order.verify(transactionManager).rollback(transactionStatus);
        order.verify(userRepository).existsByEmailHash(newEmailHash);
    }

    @Test
    void propagatesAConcurrentUpdateWithoutRetryingThePasswordCheck() {
        // Arrange
        String newEmail = "new@example.com";
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn("new-email-hash");
        stubEncryption();
        stubDecryption();
        doThrow(new OptimisticLockingFailureException("User changed")).when(verificationEmailService)
                .enqueue(userId, "enc:John", "enc:" + newEmail);

        // Act & Assert
        var request = new UpdateEmailRequest(newEmail, "Password1!");
        assertThrows(OptimisticLockingFailureException.class, () -> userService.updateUserEmail(userId, request));
        verify(transactionManager).rollback(transactionStatus);
        verify(passwordService).verifyPassword(new PasswordVerificationRequest(userId, request.password()));
    }

    @Test
    void rollsBackTheEmailChangeWhenVerificationEnqueueFails() {
        // Arrange
        String newEmail = "new@example.com";
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(deterministicHashService.hash(newEmail)).thenReturn("new-email-hash");
        stubEncryption();
        stubDecryption();
        doThrow(new IllegalStateException("Outbox write failed")).when(verificationEmailService)
                .enqueue(userId, "enc:John", "enc:" + newEmail);

        // Act & Assert
        var request = new UpdateEmailRequest(newEmail, "Password1!");
        assertThrows(IllegalStateException.class, () -> userService.updateUserEmail(userId, request));
        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(transactionStatus);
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
                () -> userService.getUserAuthDetailsByEmail(nonExistentUserEmail));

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
        assertThrows(ResourceNotFoundException.class, () -> userService.getUserAuthDetailsByUserId(nonExistentUserEId));

        // Assert
        verify(userRepository, times(1)).findById(nonExistentUserEId);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void queuesDeletionAfterCheckingThePassword() {
        // Arrange
        var request = new AccountDeletionRequest("Password1!");
        var event = ArgumentCaptor.forClass(UserDeletionRequested.class);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);

        // Act
        userService.requestDeletion(userId, request);

        // Assert
        var order = inOrder(passwordService, transactionManager, outboxService);
        order.verify(passwordService).verifyPassword(new PasswordVerificationRequest(userId, request.password()));
        order.verify(transactionManager).getTransaction(any());
        order.verify(outboxService)
                .save(eq(userId), eq("UserDeletionRequested"), eq(DELETION_REQUESTED_TOPIC), event.capture());
        order.verify(transactionManager).commit(transactionStatus);
        assertEquals(userId, event.getValue().getUserId());
        assertEquals(updatedAt, event.getValue().getOccurredAt());
        verifyNoInteractions(userRepository);
    }

    @Test
    void doesNotQueueDeletionWhenThePasswordCheckFails() {
        // Arrange
        var request = new AccountDeletionRequest("wrong-password");
        var verification = new PasswordVerificationRequest(userId, request.password());
        doThrow(new CredentialsValidationException()).when(passwordService).verifyPassword(verification);

        // Act & Assert
        assertThrows(CredentialsValidationException.class, () -> userService.requestDeletion(userId, request));
        verifyNoInteractions(outboxService, transactionManager, userRepository);
    }

    @Test
    void deletesTheUserAndQueuesOneCompletionEventOnRedelivery() {
        // Arrange
        var event = ArgumentCaptor.forClass(UserDeleted.class);
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.existsById(userId)).thenReturn(true, false);
        when(userRepository.deleteExistingById(userId)).thenReturn(1);

        // Act
        userService.deleteUser(userId);
        userService.deleteUser(userId);

        // Assert
        verify(userRepository).deleteExistingById(userId);
        verify(outboxService).save(eq(userId), eq("UserDeleted"), eq(USER_DELETED_TOPIC), event.capture());
        assertEquals(userId, event.getValue().getUserId());
        assertEquals(updatedAt, event.getValue().getOccurredAt());
        verify(transactionStatus, never()).setRollbackOnly();
    }

    @Test
    void discardsTheCompletionEventIfAnotherDeliveryAlreadyDeletedTheUser() {
        // Arrange
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.existsById(userId)).thenReturn(true);
        when(userRepository.deleteExistingById(userId)).thenReturn(0);

        // Act & Assert
        userService.deleteUser(userId);
        var order = inOrder(outboxService, userRepository, transactionStatus);
        order.verify(outboxService).save(eq(userId), eq("UserDeleted"), eq(USER_DELETED_TOPIC), any(UserDeleted.class));
        order.verify(userRepository).deleteExistingById(userId);
        order.verify(transactionStatus).setRollbackOnly();
    }

    @Test
    void rollsBackTheCompletionEventWhenDeletionFails() {
        // Arrange
        when(transactionManager.getTransaction(any())).thenReturn(transactionStatus);
        when(userRepository.existsById(userId)).thenReturn(true);
        when(userRepository.deleteExistingById(userId)).thenThrow(new DataIntegrityViolationException("Delete failed"));

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class, () -> userService.deleteUser(userId));
        var order = inOrder(outboxService, transactionManager);
        order.verify(outboxService).save(eq(userId), eq("UserDeleted"), eq(USER_DELETED_TOPIC), any(UserDeleted.class));
        order.verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(transactionStatus);
    }

    private void stubEncryption() {
        when(encryptionService.encrypt(anyString())).thenAnswer(
                invocation -> "enc:" + invocation.<String>getArgument(0));
    }

    private void stubDecryption() {
        when(encryptionService.decrypt(anyString())).thenAnswer(
                invocation -> invocation.<String>getArgument(0).substring("enc:".length()));
    }

}
