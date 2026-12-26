
package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.UpdateAddressRequest;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.mapper.AddressMapper;
import com.mariuszilinskas.streamix.users.account.model.Address;
import com.mariuszilinskas.streamix.users.account.model.AddressType;
import com.mariuszilinskas.streamix.users.account.repository.AddressRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AddressServiceImplTest {

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private FieldEncryptionService encryptionService;

    @Mock
    private Clock clock;

    private AddressServiceImpl addressService;

    private UpdateAddressRequest createRequest;
    private UpdateAddressRequest updateRequest;

    private final UUID userId = UUID.randomUUID();
    private final UUID addressId = UUID.randomUUID();

    private final Instant createdAt = Instant.parse("2024-01-01T00:00:00Z");
    private final Instant updatedAt = Instant.parse("2024-06-01T00:00:00Z");

    private Address address;
    private Address address2;

    @BeforeEach
    void setUp() {
        addressService = new AddressServiceImpl(
                addressRepository,
                encryptionService,
                new AddressMapper(encryptionService),
                clock
        );

        address = createAddress(
                addressId,
                userId,
                AddressType.BILLING,
                "enc:1 Street",
                null,
                "enc:London",
                "Camden",
                "United Kingdom",
                "enc:NW1 5HR"
        );

        address2 = createAddress(
                UUID.randomUUID(),
                userId,
                AddressType.SHIPPING,
                "enc:5 Street",
                null,
                "enc:London",
                "Edmonton",
                "United Kingdom",
                "enc:N9 6GH"
        );

        createRequest = new UpdateAddressRequest(
                AddressType.BILLING,
                "1 Street",
                null,
                "London",
                "Camden",
                "NW1 5HR",
                "United Kingdom"
        );

        updateRequest = new UpdateAddressRequest(
                AddressType.SHIPPING,
                "5 Street",
                "Apartment 2",
                "Manchester",
                "Greater Manchester",
                "M1 5GH",
                "United Kingdom"
        );
    }

    @Test
    void testCreateAddress_Success() {
        // Arrange
        ArgumentCaptor<Address> captor = ArgumentCaptor.forClass(Address.class);

        stubEncryption();
        stubDecryption();

        when(clock.instant()).thenReturn(createdAt);
        when(addressRepository.existsByUserIdAndAddressType(userId, createRequest.addressType())).thenReturn(false);

        // Act
        AddressResponse response = addressService.createAddress(userId, createRequest);

        // Assert
        assertNotNull(response);
        assertEquals(userId, response.userId());
        assertEquals(AddressType.BILLING, response.addressType());
        assertEquals("1 Street", response.street1());
        assertNull(response.street2());
        assertEquals("London", response.city());
        assertEquals("Camden", response.county());
        assertEquals("United Kingdom", response.country());
        assertEquals("NW1 5HR", response.postcode());
        assertEquals(createdAt, response.createdAt());
        assertEquals(createdAt, response.updatedAt());

        verify(addressRepository, times(1)).existsByUserIdAndAddressType(userId, createRequest.addressType());
        verify(addressRepository, times(1)).save(captor.capture());

        verify(encryptionService, times(1)).encrypt("1 Street");
        verify(encryptionService, times(1)).encrypt("London");
        verify(encryptionService, times(1)).encrypt("NW1 5HR");
        verify(encryptionService, never()).encrypt(null);

        Address savedAddress = captor.getValue();

        assertNotNull(savedAddress.getId());
        assertEquals(userId, savedAddress.getUserId());
        assertEquals("enc:1 Street", savedAddress.getEncryptedStreet1());
        assertNull(savedAddress.getEncryptedStreet2());
        assertEquals("enc:London", savedAddress.getEncryptedCity());
        assertEquals("Camden", savedAddress.getCounty());
        assertEquals("United Kingdom", savedAddress.getCountry());
        assertEquals("enc:NW1 5HR", savedAddress.getEncryptedPostcode());
    }

    @Test
    void testCreateAddress_AddressTypeAlreadyExists() {
        // Arrange
        when(addressRepository.existsByUserIdAndAddressType(userId, createRequest.addressType())).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> addressService.createAddress(userId, createRequest));

        // Assert
        verify(addressRepository, times(1)).existsByUserIdAndAddressType(userId, createRequest.addressType());
        verify(addressRepository, never()).save(any(Address.class));
        verifyNoInteractions(encryptionService);
        verifyNoInteractions(clock);
    }

    @Test
    void testGetAllAddresses_Success() {
        // Arrange
        stubDecryption();

        when(addressRepository.findAllByUserId(userId)).thenReturn(List.of(address, address2));

        // Act
        List<AddressResponse> response = addressService.getAllAddresses(userId);

        // Assert
        assertNotNull(response);
        assertEquals(2, response.size());

        assertEquals(address.getId(), response.get(0).id());
        assertEquals(AddressType.BILLING, response.get(0).addressType());
        assertEquals("1 Street", response.get(0).street1());
        assertEquals("London", response.get(0).city());

        assertEquals(address2.getId(), response.get(1).id());
        assertEquals(AddressType.SHIPPING, response.get(1).addressType());
        assertEquals("5 Street", response.get(1).street1());
        assertEquals("London", response.get(1).city());

        verify(addressRepository, times(1)).findAllByUserId(userId);

        verify(encryptionService, times(1)).decrypt("enc:1 Street");
        verify(encryptionService, times(1)).decrypt("enc:5 Street");
        verify(encryptionService, times(2)).decrypt("enc:London");
    }

    @Test
    void testGetAllAddresses_NoAddresses() {
        // Arrange
        when(addressRepository.findAllByUserId(userId)).thenReturn(List.of());

        // Act
        List<AddressResponse> response = addressService.getAllAddresses(userId);

        // Assert
        assertNotNull(response);
        assertTrue(response.isEmpty());

        verify(addressRepository, times(1)).findAllByUserId(userId);
        verifyNoInteractions(encryptionService);
    }

    @Test
    void testGetAddress_Success() {
        // Arrange
        stubDecryption();

        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.of(address));

        // Act
        AddressResponse response = addressService.getAddress(userId, addressId);

        // Assert
        assertNotNull(response);
        assertEquals(addressId, response.id());
        assertEquals(userId, response.userId());
        assertEquals(AddressType.BILLING, response.addressType());
        assertEquals("1 Street", response.street1());
        assertNull(response.street2());
        assertEquals("London", response.city());
        assertEquals("Camden", response.county());
        assertEquals("United Kingdom", response.country());
        assertEquals("NW1 5HR", response.postcode());

        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);

        verify(encryptionService, times(1)).decrypt("enc:1 Street");
        verify(encryptionService, times(1)).decrypt("enc:London");
        verify(encryptionService, times(1)).decrypt("enc:NW1 5HR");
    }

    @Test
    void testGetAddress_NonExistentAddress() {
        // Arrange
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> addressService.getAddress(userId, addressId));

        // Assert
        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verifyNoInteractions(encryptionService);
    }

    @Test
    void testUpdateAddress_Success() {
        // Arrange
        stubEncryption();
        stubDecryption();

        when(clock.instant()).thenReturn(updatedAt);
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.of(address));
        when(
                addressRepository.existsByUserIdAndAddressTypeAndIdNot(userId, updateRequest.addressType(), addressId)
        ).thenReturn(false);

        // Act
        AddressResponse response = addressService.updateAddress(userId, addressId, updateRequest);

        // Assert
        assertNotNull(response);
        assertEquals(addressId, response.id());
        assertEquals(userId, response.userId());
        assertEquals(AddressType.SHIPPING, response.addressType());
        assertEquals("5 Street", response.street1());
        assertEquals("Apartment 2", response.street2());
        assertEquals("Manchester", response.city());
        assertEquals("Greater Manchester", response.county());
        assertEquals("United Kingdom", response.country());
        assertEquals("M1 5GH", response.postcode());
        assertEquals(createdAt, response.createdAt());
        assertEquals(updatedAt, response.updatedAt());

        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verify(addressRepository, times(1)).existsByUserIdAndAddressTypeAndIdNot(
                userId,
                updateRequest.addressType(),
                addressId
        );

        verify(addressRepository, never()).save(any(Address.class));

        verify(encryptionService, times(1)).encrypt("5 Street");
        verify(encryptionService, times(1)).encrypt("Apartment 2");
        verify(encryptionService, times(1)).encrypt("Manchester");
        verify(encryptionService, times(1)).encrypt("M1 5GH");

        assertEquals("enc:5 Street", address.getEncryptedStreet1());
        assertEquals("enc:Apartment 2", address.getEncryptedStreet2());
        assertEquals("enc:Manchester", address.getEncryptedCity());
        assertEquals("Greater Manchester", address.getCounty());
        assertEquals("United Kingdom", address.getCountry());
        assertEquals("enc:M1 5GH", address.getEncryptedPostcode());
    }

    @Test
    void testUpdateAddress_NonExistentAddress() {
        // Arrange
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> addressService.updateAddress(userId, addressId, updateRequest)
        );

        // Assert
        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verify(addressRepository, never()).existsByUserIdAndAddressTypeAndIdNot(
                any(UUID.class),
                any(AddressType.class),
                any(UUID.class)
        );
        verify(addressRepository, never()).save(any(Address.class));
        verifyNoInteractions(encryptionService);
        verifyNoInteractions(clock);
    }

    @Test
    void testUpdateAddress_AddressTypeAlreadyExists() {
        // Arrange
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.of(address));

        when(
                addressRepository.existsByUserIdAndAddressTypeAndIdNot(userId, updateRequest.addressType(), addressId)
        ).thenReturn(true);

        // Act & Assert
        assertThrows(EntityExistsException.class, () -> addressService.updateAddress(userId, addressId, updateRequest));

        // Assert
        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verify(addressRepository, times(1)).existsByUserIdAndAddressTypeAndIdNot(
                userId,
                updateRequest.addressType(),
                addressId
        );

        verify(addressRepository, never()).save(any(Address.class));
        verifyNoInteractions(encryptionService);
        verifyNoInteractions(clock);

        assertEquals("enc:1 Street", address.getEncryptedStreet1());
        assertEquals("enc:London", address.getEncryptedCity());
    }

    @Test
    void testDeleteAddress_Success() {
        // Arrange
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.of(address));

        // Act
        addressService.deleteAddress(userId, addressId);

        // Assert
        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verify(addressRepository, times(1)).delete(address);
    }

    @Test
    void testDeleteAddress_NonExistentAddress() {
        // Arrange
        when(addressRepository.findByIdAndUserId(addressId, userId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> addressService.deleteAddress(userId, addressId));

        // Assert
        verify(addressRepository, times(1)).findByIdAndUserId(addressId, userId);
        verify(addressRepository, never()).delete(any(Address.class));
    }

    @Test
    void testDeleteUserAddresses_Success() {
        // Arrange
        doNothing().when(addressRepository).deleteAllByUserId(userId);

        // Act
        addressService.deleteUserAddresses(userId);

        // Assert
        verify(addressRepository, times(1)).deleteAllByUserId(userId);
    }

    private Address createAddress(
            UUID id,
            UUID userId,
            AddressType addressType,
            String encryptedStreet1,
            String encryptedStreet2,
            String encryptedCity,
            String county,
            String country,
            String encryptedPostcode
    ) {
        return new Address(
                id,
                userId,
                addressType,
                encryptedStreet1,
                encryptedStreet2,
                encryptedCity,
                county,
                country,
                encryptedPostcode,
                createdAt
        );
    }

    private void stubEncryption() {
        when(encryptionService.encrypt(anyString())).thenAnswer(
                invocation -> "enc:" + invocation.getArgument(0, String.class)
        );
    }

    private void stubDecryption() {
        when(encryptionService.decrypt(anyString())).thenAnswer(invocation -> {
            String encrypted = invocation.getArgument(0, String.class);
            return encrypted.substring("enc:".length());
        });
    }

}
