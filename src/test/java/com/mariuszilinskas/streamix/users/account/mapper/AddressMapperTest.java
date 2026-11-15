
package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.model.Address;
import com.mariuszilinskas.streamix.users.account.model.AddressType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AddressMapperTest {

    @Mock
    private FieldEncryptionService encryptionService;

    @InjectMocks
    private AddressMapper addressMapper;

    private final UUID addressId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private final Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
    private final Instant updatedAt = Instant.parse("2024-06-01T00:00:00Z");

    private Address address;

    @BeforeEach
    void setUp() {
        address = new Address(
                addressId,
                userId,
                AddressType.BILLING,
                "enc:Street 1",
                "enc:Street 2",
                "enc:City",
                "County",
                "Country",
                "enc:AB12 3CD",
                createdAt
        );
    }

    @Test
    void testToResponse_Success() {
        // Arrange
        stubDecryption();

        // Act
        AddressResponse response = addressMapper.toResponse(address);

        // Assert
        assertNotNull(response);
        assertEquals(addressId, response.id());
        assertEquals(userId, response.userId());
        assertEquals(AddressType.BILLING, response.addressType());
        assertEquals("Street 1", response.street1());
        assertEquals("Street 2", response.street2());
        assertEquals("City", response.city());
        assertEquals("County", response.county());
        assertEquals("Country", response.country());
        assertEquals("AB12 3CD", response.postcode());
        assertEquals(createdAt, response.createdAt());
        assertEquals(createdAt, response.updatedAt());

        verify(encryptionService, times(4)).decrypt(anyString());
    }

    @Test
    void testToResponse_NullOptionalFields_Success() {
        // Arrange
        address = new Address(
                addressId,
                userId,
                AddressType.SHIPPING,
                "enc:Street 1",
                null,
                "enc:City",
                null,
                "Country",
                "enc:AB12 3CD",
                createdAt
        );

        stubDecryption();

        // Act
        AddressResponse response = addressMapper.toResponse(address);

        // Assert
        assertNotNull(response);
        assertEquals(AddressType.SHIPPING, response.addressType());
        assertEquals("Street 1", response.street1());
        assertNull(response.street2());
        assertEquals("City", response.city());
        assertNull(response.county());
        assertEquals("Country", response.country());
        assertEquals("AB12 3CD", response.postcode());

        verify(encryptionService, times(3)).decrypt(anyString());
        verify(encryptionService, never()).decrypt(null);
    }

    @Test
    void testToResponse_UpdatedTimestamps_Success() {
        // Arrange
        address.update(
                AddressType.BILLING,
                "enc:New Street 1",
                null,
                "enc:New City",
                null,
                "Country",
                "enc:AB12 3CD",
                updatedAt
        );

        when(encryptionService.decrypt(anyString()))
                .thenAnswer(invocation -> {
                    String encrypted = invocation.getArgument(0);
                    return encrypted.substring("enc:".length());
                });

        // Act
        AddressResponse response = addressMapper.toResponse(address);

        // Assert
        assertNotNull(response);
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());
        assertNotEquals(response.createdAt(), response.updatedAt());
        assertEquals("New Street 1", response.street1());
        assertEquals("New City", response.city());
    }

    private void stubDecryption() {
        when(encryptionService.decrypt(anyString()))
                .thenAnswer(invocation -> {
                    String encrypted = invocation.getArgument(0);
                    return encrypted.substring("enc:".length());
                });
    }
}
