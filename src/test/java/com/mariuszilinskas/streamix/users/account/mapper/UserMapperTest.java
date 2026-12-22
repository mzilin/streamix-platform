package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.model.UserAuthority;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.model.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserMapperTest {

    @Mock
    private FieldEncryptionService encryptionService;

    @Mock
    private User user;

    @InjectMocks
    private UserMapper userMapper;

    private UUID userId;
    private Set<UserRole> roles;
    private Set<UserAuthority> authorities;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        roles = Set.of(UserRole.USER);
        authorities = Set.of();

        when(user.getId()).thenReturn(userId);
    }

    @Test
    void testToUserResponse_Success() {
        // Arrange
        when(user.getEncryptedFirstName()).thenReturn("enc:John");
        when(user.getEncryptedLastName()).thenReturn("enc:Doe");
        when(user.getEncryptedEmail()).thenReturn("enc:john@example.com");
        when(user.getCountry()).thenReturn("United Kingdom");
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        stubDecryption();

        // Act
        UserResponse response = userMapper.toUserResponse(user);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.id());
        assertEquals("John", response.firstName());
        assertEquals("Doe", response.lastName());
        assertEquals("john@example.com", response.email());
        assertEquals("United Kingdom", response.country());
        assertEquals(UserStatus.ACTIVE.name(), response.status());

        verify(encryptionService, times(3)).decrypt(anyString());
    }

    @Test
    void testToUpdateEmailResponse_Success() {
        // Arrange
        when(user.getEncryptedEmail()).thenReturn("enc:john@example.com");
        when(user.isEmailVerified()).thenReturn(true);
        stubDecryption();

        // Act
        UpdateEmailResponse response = userMapper.toUpdateEmailResponse(user);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.userId());
        assertEquals("john@example.com", response.email());
        assertTrue(response.isEmailVerified());

        verify(encryptionService, times(1)).decrypt("enc:john@example.com");
    }

    @Test
    void testToAuthDetailsResponse_Success() {
        // Arrange
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getRoles()).thenReturn(roles);
        when(user.getAuthorities()).thenReturn(authorities);

        // Act
        AuthDetailsResponse response = userMapper.toAuthDetailsResponse(user);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.userId());
        assertEquals(roles, response.roles());
        assertEquals(authorities, response.authorities());
        assertEquals(UserStatus.ACTIVE, response.status());

        verifyNoInteractions(encryptionService);
    }

    @Test
    void testToUserResponse_NullEncryptedFields_Success() {
        // Arrange
        when(user.getCountry()).thenReturn("United Kingdom");
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getEncryptedFirstName()).thenReturn(null);
        when(user.getEncryptedLastName()).thenReturn(null);
        when(user.getEncryptedEmail()).thenReturn(null);

        // Act
        UserResponse response = userMapper.toUserResponse(user);

        // Assert
        assertNotNull(response);
        assertNull(response.firstName());
        assertNull(response.lastName());
        assertNull(response.email());

        verifyNoInteractions(encryptionService);
    }

    private void stubDecryption() {
        when(encryptionService.decrypt(anyString()))
                .thenAnswer(invocation -> {
                    String encrypted = invocation.getArgument(0);
                    return encrypted.substring("enc:".length());
                });
    }
}
