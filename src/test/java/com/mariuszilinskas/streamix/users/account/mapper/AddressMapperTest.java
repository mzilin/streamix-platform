
package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.model.Address;
import com.mariuszilinskas.streamix.users.account.model.AddressType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AddressMapperTest {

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
        // Act
        AddressResponse response = AddressMapper.toResponse(
                address,
                "Street 1",
                "Street 2",
                "City",
                "AB12 3CD"
        );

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

        // Act
        AddressResponse response = AddressMapper.toResponse(
                address,
                "Street 1",
                null,
                "City",
                "AB12 3CD"
        );

        // Assert
        assertNotNull(response);
        assertNull(response.street2());
        assertNull(response.county());
        assertEquals(AddressType.SHIPPING, response.addressType());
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

        // Act
        AddressResponse response = AddressMapper.toResponse(
                address,
                "New Street 1",
                null,
                "New City",
                "AB12 3CD"
        );

        // Assert
        assertNotNull(response);
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());
        assertNotEquals(response.createdAt(), response.updatedAt());
    }

}
