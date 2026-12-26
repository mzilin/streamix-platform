package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.mapper.UserAdminMapper;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.model.UserAuthority;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.model.UserStatus;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminServiceImp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserAdminServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private FieldEncryptionService encryptionService;

    private UserAdminServiceImp userAdminService;

    private UUID userId;
    private Instant createdAt;
    private User user;
    private User user2;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        createdAt = Instant.parse("2024-01-01T00:00:00Z");
        Instant updatedAt = Instant.parse("2024-06-01T00:00:00Z");

        user = new User(
                userId,
                UUID.randomUUID(),
                "enc:John",
                "enc:Doe",
                "enc:john@example.com",
                "john-hash",
                "United Kingdom",
                createdAt
        );
        user2 = new User(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "enc:Jane",
                "enc:Doe",
                "enc:jane@example.com",
                "jane-hash",
                "United Kingdom",
                createdAt
        );

        userAdminService = new UserAdminServiceImp(
                userRepository,
                new UserAdminMapper(encryptionService),
                Clock.fixed(updatedAt, ZoneOffset.UTC)
        );
        user.verifyEmail(createdAt);
        user2.verifyEmail(createdAt);
    }

    @Test
    void testGetUsers() {
        // Arrange
        List<User> users = List.of(user, user2);

        when(userRepository.findAll()).thenReturn(users);
        when(encryptionService.decrypt(anyString())).thenAnswer(
                invocation -> invocation.<String>getArgument(0).substring(4)
        );

        // Act
        List<UserAdminResponse> response = userAdminService.getUsers();

        // Assert
        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(user.getId(), response.get(0).id());
        assertEquals("John", response.get(0).firstName());
        assertEquals(user2.getId(), response.get(1).id());
        assertEquals("Jane", response.get(1).firstName());

        verify(userRepository, times(1)).findAll();
    }

    @Test
    void testGrantUserRole_RoleIsNotPresent() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.grantUserRole(userId, UserRole.ADMIN);

        // Assert
        verify(userRepository, times(1)).findById(userId);

        assertTrue(user.getRoles().contains(UserRole.ADMIN));
        assertTrue(user.getAuthorities().contains(UserAuthority.MANAGE_SETTINGS));
    }

    @Test
    void testGrantUserRole_RoleIsPresent() {
        // Arrange
        user.grantRole(UserRole.ADMIN, createdAt);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.grantUserRole(userId, UserRole.ADMIN);

        // Assert
        verify(userRepository, times(1)).findById(userId);
        assertEquals(createdAt, user.getUpdatedAt());
    }

    @Test
    void testRemoveUserRole_RoleIsPresent() {
        // Arrange
        user.grantRole(UserRole.ADMIN, createdAt);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.removeUserRole(userId, UserRole.ADMIN);

        // Assert
        verify(userRepository, times(1)).findById(userId);

        assertFalse(user.getRoles().contains(UserRole.ADMIN));
        assertFalse(user.getAuthorities().contains(UserAuthority.MANAGE_SETTINGS));
    }

    @Test
    void testRemoveUserRole_RoleIsNotPresent() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.removeUserRole(userId, UserRole.ADMIN);

        // Assert
        verify(userRepository, times(1)).findById(userId);
        assertEquals(createdAt, user.getUpdatedAt());
    }

    @Test
    void testUpdateUserStatus_Suspend() {
        // Arrange
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.suspendUser(userId);

        // Assert
        verify(userRepository, times(1)).findById(userId);

        assertEquals(UserStatus.SUSPENDED, user.getStatus());
    }

    @Test
    void testUpdateUserStatus_Reactivate() {
        // Arrange
        user.suspendUser(createdAt);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        userAdminService.activateUser(userId);

        // Assert
        verify(userRepository, times(1)).findById(userId);

        assertEquals(UserStatus.ACTIVE, user.getStatus());
    }

}
