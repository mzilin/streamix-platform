package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.*;
import com.mariuszilinskas.streamix.users.account.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserAdminMapperTest {

    @Mock
    private FieldEncryptionService encryptionService;

    @InjectMocks
    private UserAdminMapper userAdminMapper;

    private UUID userId;
    private User user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();

        Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
        user = new User(
                userId,
                UUID.randomUUID(),
                "enc:John",
                "enc:Doe",
                "enc:john@example.com",
                "email-hash",
                "United Kingdom",
                createdAt
        );
        user.verifyEmail(createdAt);
    }

    @Test
    void testMapToUserAdminResponse_Success() {
        // Arrange
        when(encryptionService.decrypt("enc:John")).thenReturn("John");
        when(encryptionService.decrypt("enc:Doe")).thenReturn("Doe");
        when(encryptionService.decrypt("enc:john@example.com")).thenReturn("john@example.com");

        // Act
        UserAdminResponse response = userAdminMapper.toUserAdminResponse(user);

        // Assert
        assertEquals(userId, response.id());
        assertEquals("John", response.firstName());
        assertEquals("Doe", response.lastName());
        assertEquals("john@example.com", response.email());
        assertEquals(user.getCountry(), response.country());
        assertEquals(user.isEmailVerified(), response.isEmailVerified());
        assertEquals(user.getStatus().name(), response.status());
        assertEquals(user.getRoles(), response.roles());
        assertEquals(user.getAuthorities(), response.authorities());
        assertEquals(user.getCreatedAt(), response.createdAt());
    }

}
